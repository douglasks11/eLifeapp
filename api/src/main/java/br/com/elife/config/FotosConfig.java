package br.com.elife.config;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithName;

import java.util.Optional;

@ConfigMapping(prefix = "elife.fotos")
public interface FotosConfig {
    String bucket();

    /** Pasta do elifee dentro do bucket, quando ele é dividido com outro sistema. Vazio = raiz do bucket. */
    Optional<String> pasta();

    /** Endpoint que o navegador alcança para as URLs pré-assinadas. Vazio = o mesmo que o back usa (ou AWS). */
    @WithName("presign-endpoint")
    Optional<String> presignEndpoint();

    @WithName("leitura-minutos")
    int leituraMinutos();

    @WithName("tamanho-max-bytes")
    long tamanhoMaxBytes();

    @WithName("criar-bucket")
    boolean criarBucket();
}
