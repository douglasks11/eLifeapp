package br.com.elife;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static br.com.elife.TokensCasdoor.EMISSOR;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class FluxoContaCasdoorTest {

    @Test
    void contaNovaEntraSemSalaoECriaOProprio() {
        String sub = UUID.randomUUID().toString();
        String token = TokensCasdoor.acesso(sub, "Marina Dias", "marina@exemplo.com");

        given().auth().oauth2(token).get("/v1/me").then().statusCode(200)
                .body("usuario.sub", is(sub))
                .body("usuario.nome", is("Marina Dias"))
                .body("usuario.email", is("marina@exemplo.com"))
                .body("papel", nullValue());

        given().auth().oauth2(token).contentType(ContentType.JSON)
                .body(Map.of("nome", "Salão da Marina", "publico", "UNISSEX", "masterAtende", true))
                .post("/v1/saloes").then().statusCode(200)
                .body("papel", is("MASTER"))
                .body("salao.demo", is(false));
    }

    @Test
    void contaRealPassaPelasRotasPublicas() {
        String token = TokensCasdoor.acesso("u-publico", "Marina Dias", "marina@exemplo.com");
        given().auth().oauth2(token).get("/v1/demo/status").then().statusCode(200);
        given().auth().oauth2(token).get("/v1/publico/saloes/studio-demo").then().statusCode(200);
    }

    @Test
    void recusaTokenQueNaoEDeAcessoDesteApp() {
        Duration hora = Duration.ofHours(1);
        recusado(TokensCasdoor.token(EMISSOR, "outro-app", "access-token", "x", "X", "x@exemplo.com", hora));
        recusado(TokensCasdoor.token("http://outro-emissor", "elifee-dev", "access-token", "x", "X", "x@exemplo.com", hora));
        recusado(TokensCasdoor.token(EMISSOR, "elifee-dev", "id-token", "x", "X", "x@exemplo.com", hora));
        recusado(TokensCasdoor.token(EMISSOR, "elifee-dev", "refresh-token", "x", "X", "x@exemplo.com", hora));
        recusado(TokensCasdoor.token(EMISSOR, "elifee-dev", "access-token", "x", "X", "x@exemplo.com", hora.negated()));
        recusado("nao.e.token");
    }

    private void recusado(String token) {
        given().auth().oauth2(token).get("/v1/me").then().statusCode(401);
    }
}
