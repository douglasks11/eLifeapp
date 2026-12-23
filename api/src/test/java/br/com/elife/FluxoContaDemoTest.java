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
class FluxoContaDemoTest {

    @BeforeEach
    void reset() {
        given().post("/v1/demo/reset").then().statusCode(200);
    }

    private String login(String persona) {
        return given().contentType(ContentType.JSON).body(Map.of("persona", persona))
                .post("/v1/demo/login").then().statusCode(200)
                .extract().path("token");
    }

    @Test
    void semTokenRecebe401() {
        given().get("/v1/me").then().statusCode(401);
    }

    @Test
    void personasEMasterDoSalaoDemo() {
        given().get("/v1/demo/personas").then().statusCode(200).body("chave", hasItems("master", "prof1", "prof2", "cliente", "novo"));

        given().auth().oauth2(login("master")).get("/v1/me").then().statusCode(200)
                .body("papel", is("MASTER"))
                .body("salao.slug", is("studio-demo"))
                .body("salao.demo", is(true));

        given().auth().oauth2(login("prof1")).get("/v1/me").then()
                .body("papel", is("PROFISSIONAL"));

        given().auth().oauth2(login("cliente")).get("/v1/me").then()
                .body("papel", nullValue())
                .body("salao", nullValue());
    }

    @Test
    void limiteDeDoisProfissionaisEConvite() {
        String master = login("master");

        given().auth().oauth2(master).get("/v1/salao/equipe").then().statusCode(200)
                .body("membros", hasSize(3))
                .body("limiteProfissionais", is(2))
                .body("vagasRestantes", is(0));

        // Salão cheio: convite recusado.
        given().auth().oauth2(master).contentType(ContentType.JSON)
                .body(Map.of("nome", "Paula", "email", "paula@exemplo.com"))
                .post("/v1/salao/equipe/convites").then().statusCode(422)
                .body("erro", is("limite_profissionais"));

        // Profissional não pode convidar.
        given().auth().oauth2(login("prof1")).contentType(ContentType.JSON)
                .body(Map.of("nome", "Paula", "email", "paula@exemplo.com"))
                .post("/v1/salao/equipe/convites").then().statusCode(403);

        // Remove a Juliana e libera a vaga.
        List<Map<String, Object>> membros = given().auth().oauth2(master).get("/v1/salao/equipe")
                .then().extract().path("membros");
        String julianaId = membros.stream().filter(m -> "Juliana Lima".equals(m.get("nome")))
                .findFirst().orElseThrow().get("id").toString();
        given().auth().oauth2(master).delete("/v1/salao/equipe/membros/" + julianaId).then().statusCode(204);

        String link = given().auth().oauth2(master).contentType(ContentType.JSON)
                .body(Map.of("nome", "Paula", "email", "paula@exemplo.com"))
                .post("/v1/salao/equipe/convites").then().statusCode(201)
                .extract().path("link");
        String token = link.substring(link.lastIndexOf('/') + 1);

        // Convite pendente ocupa a vaga.
        given().auth().oauth2(master).contentType(ContentType.JSON)
                .body(Map.of("nome", "Outra", "email", "outra@exemplo.com"))
                .post("/v1/salao/equipe/convites").then().statusCode(422);

        given().get("/v1/convites/" + token).then().statusCode(200)
                .body("valido", is(true)).body("salaoNome", is("Studio Demo elifee"));

        String novo = login("novo");
        given().auth().oauth2(novo).post("/v1/convites/" + token + "/aceitar").then().statusCode(204);
        given().auth().oauth2(novo).get("/v1/me").then().body("papel", is("PROFISSIONAL"));

        // Convite não pode ser reutilizado.
        given().auth().oauth2(login("novo")).post("/v1/convites/" + token + "/aceitar").then().statusCode(422)
                .body("erro", is("convite_invalido"));
    }

    @Test
    void onboardingCriaSalaoEViraMaster() {
        String novo = login("novo");
        given().auth().oauth2(novo).get("/v1/me").then().body("papel", nullValue());

        given().auth().oauth2(novo).contentType(ContentType.JSON)
                .body(Map.of("nome", "Barbearia São João", "publico", "MASCULINO"))
                .post("/v1/saloes").then().statusCode(200)
                .body("papel", is("MASTER"))
                .body("salao.slug", is("barbearia-sao-joao"))
                .body("salao.publico", is("MASCULINO"));

        // Não pode criar um segundo salão.
        given().auth().oauth2(novo).contentType(ContentType.JSON)
                .body(Map.of("nome", "Outro"))
                .post("/v1/saloes").then().statusCode(422).body("erro", is("ja_tem_salao"));
    }
}
