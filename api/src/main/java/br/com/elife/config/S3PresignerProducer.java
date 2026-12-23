package br.com.elife.config;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.config.ConfigProvider;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;

/**
 * Presigner dedicado às URLs que o NAVEGADOR usa (mesmo padrão do QuebradaNews).
 * O endpoint interno do back (quarkus.s3.endpoint-override) pode não ser alcançável pelo cliente,
 * então elife.fotos.presign-endpoint tem prioridade. Não injeta o presigner padrão (evita ciclo CDI).
 */
@Slf4j
@ApplicationScoped
public class S3PresignerProducer {

    @Inject
    FotosConfig config;

    @ConfigProperty(name = "quarkus.s3.aws.region", defaultValue = "us-east-1")
    String region;
    @ConfigProperty(name = "quarkus.s3.aws.credentials.static-provider.access-key-id", defaultValue = "test")
    String accessKeyId;
    @ConfigProperty(name = "quarkus.s3.aws.credentials.static-provider.secret-access-key", defaultValue = "test")
    String secretAccessKey;

    @Produces
    @Singleton
    @Named("fotosPresigner")
    public S3Presigner fotosPresigner() {
        String endpoint = config.presignEndpoint().map(String::trim).filter(v -> !v.isBlank())
                .orElseGet(() -> ConfigProvider.getConfig().getOptionalValue("quarkus.s3.endpoint-override", String.class)
                        .map(String::trim).orElse(""));
        log.info("[S3_PRESIGNER] endpoint='{}' region='{}'", endpoint.isBlank() ? "<AWS>" : endpoint, region);
        S3Presigner.Builder b = S3Presigner.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKeyId, secretAccessKey)))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build());
        if (!endpoint.isBlank()) b.endpointOverride(URI.create(endpoint));
        return b.build();
    }
}
