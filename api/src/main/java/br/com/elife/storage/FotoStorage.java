package br.com.elife.storage;

import br.com.elife.config.FotosConfig;
import br.com.elife.exception.RegraNegocioException;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fotos num bucket S3 privado. O navegador sobe direto por PUT pré-assinado (tipo e tamanho travados na assinatura)
 * e lê por GET pré-assinado. A API só guarda a chave e confere o objeto antes de aceitar.
 */
@ApplicationScoped
@Slf4j
public class FotoStorage {

    /** Só imagem raster. SVG fica de fora de propósito (carrega script). */
    static final Map<String, String> TIPOS = Map.of("image/jpeg", ".jpg", "image/png", ".png", "image/webp", ".webp");

    public record Upload(String key, String uploadUrl, String contentType, Instant expiraEm) {
    }

    private record UrlCache(String url, Instant renovarEm) {
    }

    private final Map<String, UrlCache> cacheLeitura = new ConcurrentHashMap<>();

    @Inject
    FotosConfig config;
    @Inject
    S3Client s3;
    @Inject
    @Named("fotosPresigner")
    S3Presigner presigner;
    @ConfigProperty(name = "elife.web-url")
    String webUrl;

    void aoSubir(@Observes StartupEvent ev) {
        if (!config.criarBucket()) return;
        try {
            try {
                s3.headBucket(b -> b.bucket(config.bucket()));
            } catch (NoSuchBucketException e) {
                s3.createBucket(b -> b.bucket(config.bucket()));
                log.info("[FOTOS] Bucket {} criado", config.bucket());
            }
            s3.putBucketCors(b -> b.bucket(config.bucket()).corsConfiguration(c -> c.corsRules(CORSRule.builder()
                    .allowedOrigins(webUrl).allowedMethods("PUT", "GET", "HEAD").allowedHeaders("*")
                    .exposeHeaders("ETag").maxAgeSeconds(3000).build())));
        } catch (Exception e) {
            // Sem S3 local o resto do app funciona; só as fotos ficam indisponíveis.
            log.warn("[FOTOS] Não deu para preparar o bucket {}: {}", config.bucket(), e.getMessage());
        }
    }

    /** URL de envio para uma chave nova dentro de {prefixo}. */
    public Upload novoUpload(String prefixo, String contentType, long tamanhoBytes) {
        String tipo = contentType == null ? "" : contentType.trim().toLowerCase();
        if (!TIPOS.containsKey(tipo)) {
            throw new RegraNegocioException("foto_tipo", "Use uma foto JPG, PNG ou WEBP.");
        }
        if (tamanhoBytes <= 0 || tamanhoBytes > config.tamanhoMaxBytes()) {
            throw new RegraNegocioException("foto_tamanho", "A foto precisa ter até " + config.tamanhoMaxBytes() / (1024 * 1024) + " MB.");
        }
        String key = prefixo + UUID.randomUUID() + TIPOS.get(tipo);
        Duration validade = Duration.ofMinutes(config.uploadMinutos());
        String url = presigner.presignPutObject(PutObjectPresignRequest.builder()
                .signatureDuration(validade)
                .putObjectRequest(PutObjectRequest.builder().bucket(config.bucket()).key(key)
                        .contentType(tipo).contentLength(tamanhoBytes).build())
                .build()).url().toString();
        log.debug("[FOTOS] Upload assinado key={}", key);
        return new Upload(key, url, tipo, Instant.now().plus(validade));
    }

    /** Confere que a chave é do dono esperado e que o arquivo chegou com tipo e tamanho válidos. */
    public void validarEnviada(String key, String prefixoEsperado) {
        if (key == null || !key.startsWith(prefixoEsperado) || key.contains("..")) {
            throw new RegraNegocioException("foto_invalida", "Foto inválida para este cadastro.");
        }
        HeadObjectResponse h;
        try {
            h = s3.headObject(b -> b.bucket(config.bucket()).key(key));
        } catch (NoSuchKeyException e) {
            throw new RegraNegocioException("foto_nao_enviada", "A foto ainda não chegou. Tente enviar de novo.");
        } catch (S3Exception e) {
            if (e.statusCode() == 404) throw new RegraNegocioException("foto_nao_enviada", "A foto ainda não chegou. Tente enviar de novo.");
            throw e;
        }
        if (h.contentLength() > config.tamanhoMaxBytes() || !TIPOS.containsKey(String.valueOf(h.contentType()).toLowerCase())) {
            apagar(key);
            throw new RegraNegocioException("foto_invalida", "Arquivo de foto inválido.");
        }
    }

    /** URL de leitura; reaproveita a mesma URL por metade da validade para o navegador usar o cache. */
    public String urlLeitura(String key) {
        if (key == null || key.isBlank()) return null;
        Instant agora = Instant.now();
        UrlCache c = cacheLeitura.get(key);
        if (c != null && agora.isBefore(c.renovarEm())) return c.url();
        Duration validade = Duration.ofMinutes(config.leituraMinutos());
        String url = presigner.presignGetObject(GetObjectPresignRequest.builder()
                .signatureDuration(validade)
                .getObjectRequest(GetObjectRequest.builder().bucket(config.bucket()).key(key).build())
                .build()).url().toString();
        cacheLeitura.put(key, new UrlCache(url, agora.plus(validade.dividedBy(2))));
        return url;
    }

    /** Remove sem falhar a operação principal (foto trocada, cadastro removido). */
    public void apagar(String key) {
        if (key == null || key.isBlank()) return;
        cacheLeitura.remove(key);
        try {
            s3.deleteObject(b -> b.bucket(config.bucket()).key(key));
        } catch (Exception e) {
            log.warn("[FOTOS] Não deu para apagar key={}: {}", key, e.getMessage());
        }
    }

    /** Apaga tudo sob um prefixo (ex.: reset do salão demo). */
    public void apagarPrefixo(String prefixo) {
        try {
            ListObjectsV2Response l = s3.listObjectsV2(b -> b.bucket(config.bucket()).prefix(prefixo));
            for (S3Object o : l.contents()) apagar(o.key());
        } catch (Exception e) {
            log.warn("[FOTOS] Não deu para limpar prefixo={}: {}", prefixo, e.getMessage());
        }
    }

    public static String prefixoMembro(UUID salaoId, UUID membroId) {
        return "saloes/" + salaoId + "/membros/" + membroId + "/";
    }

    public static String prefixoCliente(UUID salaoId, UUID clienteId) {
        return "saloes/" + salaoId + "/clientes/" + clienteId + "/";
    }
}
