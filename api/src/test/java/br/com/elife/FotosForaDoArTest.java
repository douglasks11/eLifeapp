package br.com.elife;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static br.com.elife.FluxoCatalogoJornadaTest.login;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

/** Bucket errado em produção: quem envia recebe uma mensagem clara e a administração vê o motivo. */
@QuarkusTest
@TestProfile(FotosForaDoArTest.BucketErrado.class)
class FotosForaDoArTest {

    public static class BucketErrado implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("elife.fotos.bucket", "bucket-que-nao-existe", "elife.fotos.criar-bucket", "false");
        }
    }

    @Test
    void envioFalhaComMensagemEOPainelMostraOMotivo() {
        given().post("/v1/demo/reset").then().statusCode(200);
        FluxoFotosTest.enviar(login("master"), "/v1/salao/aparencia/capa", "image/png", FluxoFotosTest.PNG)
                .statusCode(422).body("erro", is("fotos_indisponiveis"));
        given().get("/v1/publico/saloes/studio-demo").then().statusCode(200).body("capaUrl", nullValue());
        given().auth().oauth2(login("admin")).get("/v1/admin/resumo").then().statusCode(200)
                .body("problemaFotos", containsString("não existe"));
    }
}
