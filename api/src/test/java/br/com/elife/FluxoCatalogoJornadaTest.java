package br.com.elife;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class FluxoCatalogoJornadaTest {

    String master, prof1, prof2, idProf1, idProf2;

    @BeforeEach
    void preparar() {
        given().post("/v1/demo/reset").then().statusCode(200);
        master = login("master");
        prof1 = login("prof1");
        prof2 = login("prof2");
        idProf1 = given().auth().oauth2(prof1).get("/v1/me").then().extract().path("membroId");
        idProf2 = given().auth().oauth2(prof2).get("/v1/me").then().extract().path("membroId");
    }

    static String login(String persona) {
        return given().contentType(ContentType.JSON).body(Map.of("persona", persona))
                .post("/v1/demo/login").then().statusCode(200).extract().path("token");
    }

    static Map<String, Object> servico(String nome, int duracao) {
        return Map.of("nome", nome, "categoria", "CORTE", "duracaoMin", duracao, "intervaloMin", 5, "precoCentavos", 5000);
    }

    @Test
    void servicosRespeitamPermissao() {
        given().auth().oauth2(prof1).get("/v1/salao/membros/" + idProf1 + "/servicos").then().statusCode(200)
                .body("nome", hasItems("Corte masculino", "Barba"));

        // Profissional cria para si…
        given().auth().oauth2(prof1).contentType(ContentType.JSON).body(servico("Sobrancelha", 15))
                .post("/v1/salao/membros/" + idProf1 + "/servicos").then().statusCode(201)
                .body("duracaoMin", is(15));
        // …mas não para outro profissional.
        given().auth().oauth2(prof1).contentType(ContentType.JSON).body(servico("Sobrancelha", 15))
                .post("/v1/salao/membros/" + idProf2 + "/servicos").then().statusCode(403);
        // O master pode para qualquer um.
        String id = given().auth().oauth2(master).contentType(ContentType.JSON).body(servico("Franja", 20))
                .post("/v1/salao/membros/" + idProf2 + "/servicos").then().statusCode(201).extract().path("id");

        // Validação de duração.
        given().auth().oauth2(master).contentType(ContentType.JSON).body(servico("Relâmpago", 2))
                .post("/v1/salao/membros/" + idProf2 + "/servicos").then().statusCode(400);

        // Prof1 não edita serviço da Juliana; ela edita.
        given().auth().oauth2(prof1).contentType(ContentType.JSON).body(servico("Franja", 25))
                .put("/v1/salao/servicos/" + id).then().statusCode(403);
        given().auth().oauth2(prof2).contentType(ContentType.JSON).body(servico("Franja reta", 25))
                .put("/v1/salao/servicos/" + id).then().statusCode(200).body("nome", is("Franja reta"));
        given().auth().oauth2(prof2).delete("/v1/salao/servicos/" + id).then().statusCode(204);
    }

    @Test
    void jornadaValidaSobreposicao() {
        given().auth().oauth2(master).get("/v1/salao/membros/" + idProf1 + "/jornada").then().statusCode(200)
                .body("faixas", hasSize(9));

        List<Map<String, Object>> sobreposta = List.of(
                Map.of("diaSemana", 2, "inicio", "09:00", "fim", "13:00"),
                Map.of("diaSemana", 2, "inicio", "12:00", "fim", "18:00"));
        given().auth().oauth2(prof1).contentType(ContentType.JSON).body(Map.of("faixas", sobreposta))
                .put("/v1/salao/membros/" + idProf1 + "/jornada").then().statusCode(422)
                .body("erro", is("jornada_sobreposta"));

        List<Map<String, Object>> ok = List.of(
                Map.of("diaSemana", 3, "inicio", "13:00", "fim", "18:00"),
                Map.of("diaSemana", 3, "inicio", "08:00", "fim", "12:00"));
        given().auth().oauth2(prof1).contentType(ContentType.JSON).body(Map.of("faixas", ok))
                .put("/v1/salao/membros/" + idProf1 + "/jornada").then().statusCode(200)
                .body("faixas", hasSize(2))
                .body("faixas[0].inicio", is("08:00"));

        given().auth().oauth2(prof2).contentType(ContentType.JSON).body(Map.of("faixas", ok))
                .put("/v1/salao/membros/" + idProf1 + "/jornada").then().statusCode(403);
    }

    @Test
    void bloqueiosERegras() {
        given().auth().oauth2(prof1).contentType(ContentType.JSON)
                .body(Map.of("tipo", "FOLGA", "inicio", "2027-01-10T18:00", "fim", "2027-01-10T09:00"))
                .post("/v1/salao/membros/" + idProf1 + "/bloqueios").then().statusCode(422);

        String id = given().auth().oauth2(prof1).contentType(ContentType.JSON)
                .body(Map.of("tipo", "FERIAS", "inicio", "2027-01-10T00:00", "fim", "2027-01-20T00:00", "motivo", "Férias"))
                .post("/v1/salao/membros/" + idProf1 + "/bloqueios").then().statusCode(201).extract().path("id");

        given().auth().oauth2(master).queryParam("de", "2027-01-01").queryParam("ate", "2027-01-31")
                .get("/v1/salao/membros/" + idProf1 + "/bloqueios").then().statusCode(200)
                .body("tipo", hasItem("FERIAS"));

        given().auth().oauth2(prof2).delete("/v1/salao/bloqueios/" + id).then().statusCode(403);
        given().auth().oauth2(master).delete("/v1/salao/bloqueios/" + id).then().statusCode(204);

        given().auth().oauth2(master).contentType(ContentType.JSON)
                .body(Map.of("antecedenciaMinHoras", 4, "antecedenciaMaxDias", 30))
                .put("/v1/salao/regras").then().statusCode(200)
                .body("antecedenciaMinHoras", is(4)).body("antecedenciaMaxDias", is(30));
        given().auth().oauth2(prof1).contentType(ContentType.JSON)
                .body(Map.of("antecedenciaMinHoras", 0, "antecedenciaMaxDias", 30))
                .put("/v1/salao/regras").then().statusCode(403);
    }
}
