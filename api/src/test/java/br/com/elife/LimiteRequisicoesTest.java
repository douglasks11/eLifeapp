package br.com.elife;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

/** Limite de chamadas por visitante ligado, como em produção. */
@QuarkusTest
@TestProfile(LimiteRequisicoesTest.ComLimite.class)
class LimiteRequisicoesTest {

    public static class ComLimite implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("elife.limite.ativo", "true");
        }
    }

    static int agendar(String ip) {
        // Corpo inválido de propósito: a tentativa conta do mesmo jeito.
        return given().header("CF-Connecting-IP", ip).header("Origin", "http://localhost:5175").contentType(ContentType.JSON).body("{}")
                .post("/v1/publico/saloes/studio-demo/agendamentos").statusCode();
    }

    @Test
    void barraRajadaPorVisitante() {
        for (int i = 0; i < 10; i++) org.junit.jupiter.api.Assertions.assertEquals(400, agendar("203.0.113.7"));
        given().header("CF-Connecting-IP", "203.0.113.7").header("Origin", "http://localhost:5175")
                .contentType(ContentType.JSON).body("{}")
                .post("/v1/publico/saloes/studio-demo/agendamentos").then().statusCode(429)
                .body("erro", is("muitas_tentativas")).header("Retry-After", notNullValue())
                .header("Access-Control-Allow-Origin", is("http://localhost:5175")); // sem isto o site não leria a mensagem

        // Outro visitante e as outras rotas seguem normais.
        org.junit.jupiter.api.Assertions.assertEquals(400, agendar("203.0.113.8"));
        given().header("CF-Connecting-IP", "203.0.113.7").get("/v1/publico/saloes/nao-existe").then().statusCode(404);

        // IPv6: trocar o fim do endereço não escapa do limite.
        for (int i = 1; i <= 10; i++) org.junit.jupiter.api.Assertions.assertEquals(400, agendar("2001:db8:1:2::" + i));
        org.junit.jupiter.api.Assertions.assertEquals(429, agendar("2001:db8:1:2:aaaa::1"));
        org.junit.jupiter.api.Assertions.assertEquals(400, agendar("2001:db8:1:3::1"));
    }
}
