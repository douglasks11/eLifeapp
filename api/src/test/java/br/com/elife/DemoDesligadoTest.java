package br.com.elife;

import br.com.elife.auth.DemoTokenIssuer;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;

/** Como em produção: sem demo, um token assinado com a chave demo (que está no repositório) não entra. */
@QuarkusTest
@TestProfile(DemoDesligadoTest.SemDemo.class)
class DemoDesligadoTest {

    public static class SemDemo implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("elife.demo.enabled", "false");
        }
    }

    @Test
    void tokenDemoERecusadoEOCasdoorContinuaValendo() {
        given().get("/v1/demo/status").then().statusCode(200).body("habilitado", is(false));
        given().auth().oauth2(new DemoTokenIssuer().emitir("demo-master", "Carla", "carla@exemplo.com"))
                .get("/v1/me").then().statusCode(401);
        given().auth().oauth2(TokensCasdoor.acesso("u1", "Marina", "marina@exemplo.com"))
                .get("/v1/me").then().statusCode(200);
    }
}
