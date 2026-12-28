package br.com.elife;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static br.com.elife.FluxoCatalogoJornadaTest.login;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Fotos enviadas pela API para o S3 (LocalStack) e lidas por URL pré-assinada. */
@QuarkusTest
class FluxoFotosTest {

    /** PNG 1x1. */
    static final byte[] PNG = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==");

    String master;

    @BeforeEach
    void preparar() {
        given().post("/v1/demo/reset").then().statusCode(200);
        master = login("master");
    }

    String idMembro(String token, String nome) {
        List<Map<String, Object>> l = given().auth().oauth2(token).get("/v1/salao/equipe").then().statusCode(200).extract().path("membros");
        return (String) l.stream().filter(m -> nome.equals(m.get("nome"))).findFirst().orElseThrow().get("id");
    }

    static ValidatableResponse enviar(String token, String caminho, String tipo, byte[] bytes) {
        return given().auth().oauth2(token).contentType(tipo).body(bytes).put(caminho).then();
    }

    static byte[] baixar(String url) throws Exception {
        HttpResponse<byte[]> r = HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(url)).build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, r.statusCode());
        return r.body();
    }

    @Test
    void fotoDoProfissionalAparecePraEquipeEPraPaginaPublica() throws Exception {
        String rafael = idMembro(master, "Rafael Souza");
        String foto = "/v1/salao/membros/" + rafael + "/foto";
        String url = enviar(master, foto, "image/png", PNG).statusCode(200).extract().path("fotoUrl");
        assertArrayEquals(PNG, baixar(url));

        given().get("/v1/publico/saloes/studio-demo").then().statusCode(200)
                .body("profissionais.find { it.nome == 'Rafael Souza' }.fotoUrl", startsWith("http"))
                .body("profissionais.find { it.nome == 'Rafael Souza' }.bio", containsString("Barbeiro"));

        // Profissional muda a própria apresentação e a própria foto, mas não a de outra pessoa.
        String prof1 = login("prof1");
        given().auth().oauth2(prof1).contentType(ContentType.JSON).body(Map.of("bio", "Degradê e barba."))
                .put("/v1/salao/membros/" + rafael + "/bio").then().statusCode(200).body("bio", is("Degradê e barba."));
        enviar(prof1, foto, "image/png", PNG).statusCode(200);
        enviar(prof1, "/v1/salao/membros/" + idMembro(prof1, "Carla Mendes") + "/foto", "image/png", PNG).statusCode(403);

        given().auth().oauth2(master).delete(foto).then().statusCode(204);
        given().auth().oauth2(master).get("/v1/salao/equipe").then()
                .body("membros.find { it.nome == 'Rafael Souza' }.fotoUrl", nullValue());
    }

    @Test
    void fotoDoClienteEValidacoes() {
        List<Map<String, Object>> l = given().auth().oauth2(master).get("/v1/salao/crm/clientes").then().extract().path("");
        String camila = (String) l.stream().filter(c -> "Camila Torres".equals(c.get("nome"))).findFirst().orElseThrow().get("id");
        String foto = "/v1/salao/crm/clientes/" + camila + "/foto";

        enviar(master, foto, "image/svg+xml", "<svg/>".getBytes()).statusCode(415);
        // Vale o conteúdo, não o tipo declarado.
        enviar(master, foto, "image/png", "<svg/>".getBytes()).statusCode(422).body("erro", is("foto_tipo"));
        enviar(master, foto, "image/png", new byte[6 * 1024 * 1024]).statusCode(422).body("erro", is("foto_tamanho"));
        given().contentType("image/png").body(PNG).put(foto).then().statusCode(401);

        enviar(master, foto, "image/png", PNG).statusCode(200).body("fotoUrl", startsWith("http"));
        given().auth().oauth2(master).get("/v1/salao/crm/clientes/" + camila).then().statusCode(200)
                .body("resumo.fotoUrl", startsWith("http"));
    }

    @Test
    void capaEPlanoDeFundoAparecemNaPaginaPublica() throws Exception {
        String base = "/v1/salao/aparencia";
        given().get("/v1/publico/saloes/studio-demo").then().body("capaUrl", nullValue()).body("fundo", is("PADRAO"));

        enviar(master, base + "/capa", "image/png", PNG).statusCode(200).body("capaUrl", startsWith("http"));
        String capa = given().get("/v1/publico/saloes/studio-demo").then().extract().path("capaUrl");
        assertArrayEquals(PNG, baixar(capa));

        // FOTO só depois de enviar uma; trocar de cor não perde a foto.
        fundo("FOTO").statusCode(422).body("erro", is("fundo_sem_foto"));
        fundo("ROXO").statusCode(400);
        enviar(master, base + "/fundo/foto", "image/png", PNG).statusCode(200).body("fundo", is("FOTO")).body("fundoUrl", startsWith("http"));
        given().get("/v1/publico/saloes/studio-demo").then().body("fundo", is("FOTO")).body("fundoUrl", startsWith("http"));
        fundo("MENTA").statusCode(200).body("fundo", is("MENTA"));
        given().get("/v1/publico/saloes/studio-demo").then().body("fundo", is("MENTA")).body("fundoUrl", nullValue());
        fundo("FOTO").statusCode(200);
        given().auth().oauth2(master).delete(base + "/fundo/foto").then().statusCode(200).body("fundo", is("PADRAO")).body("fundoUrl", nullValue());
        given().auth().oauth2(master).delete(base + "/capa").then().statusCode(200).body("capaUrl", nullValue());

        // Editar os dados do salão não mexe na aparência; profissional não muda nada aqui.
        fundo("CEU").statusCode(200);
        given().auth().oauth2(master).contentType(ContentType.JSON).body(Map.of("nome", "Studio Demo elifee", "publico", "UNISSEX"))
                .put("/v1/salao").then().statusCode(200).body("fundo", is("CEU"));
        enviar(login("prof1"), base + "/capa", "image/png", PNG).statusCode(403);
    }

    private ValidatableResponse fundo(String f) {
        return given().auth().oauth2(master).contentType(ContentType.JSON).body(Map.of("fundo", f)).put("/v1/salao/aparencia/fundo").then();
    }
}
