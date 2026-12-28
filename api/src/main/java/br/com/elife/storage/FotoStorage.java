package br.com.elife.storage;

import br.com.elife.config.FotosConfig;
import br.com.elife.exception.RegraNegocioException;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fotos num bucket S3 privado. O navegador envia a imagem para a API, que confere o conteúdo e grava no bucket;
 * a leitura é por GET pré-assinado. Assim o bucket não precisa de CORS e um erro do S3 fica no log da API.
 */
@ApplicationScoped
@Slf4j
public class FotoStorage {

    public static final String JPEG = "image/jpeg";
    public static final String PNG = "image/png";
    public static final String WEBP = "image/webp";

    /** Só imagem raster. SVG fica de fora de propósito (carrega script). */
    private static final Map<String, String> EXTENSAO = Map.of(JPEG, ".jpg", PNG, ".png", WEBP, ".webp");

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

    void aoSubir(@Observes StartupEvent ev) {
        if (!config.criarBucket()) return;
        try {
            try {
                s3.headBucket(b -> b.bucket(config.bucket()));
            } catch (NoSuchBucketException e) {
                s3.createBucket(b -> b.bucket(config.bucket()));
                log.info("[FOTOS] Bucket {} criado", config.bucket());
            }
        } catch (Exception e) {
            // Sem S3 local o resto do app funciona; só as fotos ficam indisponíveis.
            log.warn("[FOTOS] Não deu para preparar o bucket {}: {}", config.bucket(), e.getMessage());
        }
    }

    /** Confere e grava a imagem numa chave nova dentro de {prefixo}. Devolve a chave. */
    public String guardar(String prefixo, byte[] imagem) {
        int tamanho = imagem == null ? 0 : imagem.length;
        if (tamanho == 0 || tamanho > config.tamanhoMaxBytes()) {
            throw new RegraNegocioException("foto_tamanho", "A foto precisa ter até " + config.tamanhoMaxBytes() / (1024 * 1024) + " MB.");
        }
        String tipo = tipoReal(imagem);
        if (tipo == null) {
            throw new RegraNegocioException("foto_tipo", "Use uma foto JPG, PNG ou WEBP.");
        }
        String key = prefixo + UUID.randomUUID() + EXTENSAO.get(tipo);
        try {
            s3.putObject(b -> b.bucket(config.bucket()).key(noBucket(key)).contentType(tipo), RequestBody.fromBytes(imagem));
        } catch (SdkException e) {
            log.error("[FOTOS] Falha ao gravar no bucket {}: {} ({})", config.bucket(), motivo(e), e.getMessage());
            throw new RegraNegocioException("fotos_indisponiveis",
                    "O envio de fotos está fora do ar no momento. O resto do app funciona normalmente.");
        }
        return key;
    }

    /** Null quando o bucket responde; senão, o que está errado (para o painel de administração). */
    public String problema() {
        try {
            s3.headBucket(b -> b.bucket(config.bucket()));
            return null;
        } catch (SdkException e) {
            log.warn("[FOTOS] Bucket {} com problema: {} ({})", config.bucket(), motivo(e), e.getMessage());
            return motivo(e);
        }
    }

    private String motivo(SdkException e) {
        int status = e instanceof S3Exception s ? s.statusCode() : 0;
        return switch (status) {
            case 0 -> "O servidor não conseguiu falar com o S3.";
            case 301, 400 -> "Região do bucket ou chave da AWS incorreta (AWS_REGION, AWS_ACCESS_KEY_ID).";
            case 403 -> "Chave da AWS inválida ou sem permissão no bucket \"" + config.bucket() + "\".";
            case 404 -> "O bucket \"" + config.bucket() + "\" não existe (ELIFE_FOTOS_BUCKET).";
            default -> "O S3 respondeu com erro " + status + ".";
        };
    }

    /** Tipo pelo conteúdo: o Content-Type vem do cliente e não prova nada. */
    static String tipoReal(byte[] b) {
        if (comecaCom(b, 0, 0xFF, 0xD8, 0xFF)) return JPEG;
        if (comecaCom(b, 0, 0x89, 'P', 'N', 'G')) return PNG;
        if (comecaCom(b, 0, 'R', 'I', 'F', 'F') && comecaCom(b, 8, 'W', 'E', 'B', 'P')) return WEBP;
        return null;
    }

    private static boolean comecaCom(byte[] b, int de, int... esperado) {
        if (b.length < de + esperado.length) return false;
        for (int i = 0; i < esperado.length; i++) {
            if ((b[de + i] & 0xFF) != esperado[i]) return false;
        }
        return true;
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
                .getObjectRequest(GetObjectRequest.builder().bucket(config.bucket()).key(noBucket(key)).build())
                .build()).url().toString();
        cacheLeitura.put(key, new UrlCache(url, agora.plus(validade.dividedBy(2))));
        return url;
    }

    /** Remove sem falhar a operação principal (foto trocada, cadastro removido). */
    public void apagar(String key) {
        if (key == null || key.isBlank()) return;
        cacheLeitura.remove(key);
        try {
            s3.deleteObject(b -> b.bucket(config.bucket()).key(noBucket(key)));
        } catch (Exception e) {
            log.warn("[FOTOS] Não deu para apagar key={}: {}", key, e.getMessage());
        }
    }

    /** Apaga tudo sob um prefixo (salão excluído, reset do demo). */
    public void apagarPrefixo(String prefixo) {
        try {
            s3.listObjectsV2Paginator(b -> b.bucket(config.bucket()).prefix(noBucket(prefixo))).contents()
                    .forEach(o -> apagar(o.key().substring(noBucket("").length())));
        } catch (Exception e) {
            log.warn("[FOTOS] Não deu para limpar prefixo={}: {}", prefixo, e.getMessage());
        }
    }

    /** Chave completa no S3. O banco guarda a chave sem a pasta, então mudar de bucket não mexe nos registros. */
    private String noBucket(String key) {
        String pasta = config.pasta().map(p -> p.strip().replaceAll("^/+|/+$", "")).orElse("");
        return pasta.isEmpty() ? key : pasta + "/" + key;
    }

    public static String prefixoSalao(UUID salaoId) {
        return "saloes/" + salaoId + "/";
    }

    public static String prefixoAparencia(UUID salaoId) {
        return prefixoSalao(salaoId) + "aparencia/";
    }

    public static String prefixoMembro(UUID salaoId, UUID membroId) {
        return prefixoSalao(salaoId) + "membros/" + membroId + "/";
    }

    /** Foto da pessoa como cliente: é da conta, então fica fora da pasta dos salões. */
    public static String prefixoCliente(UUID usuarioId) {
        return "clientes/" + usuarioId + "/";
    }
}
