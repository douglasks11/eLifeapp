package br.com.elife;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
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
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Foto por URL pré-assinada: pede a URL, o "navegador" sobe direto ao S3 (LocalStack) e a API confirma. */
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

    static Map<String, Object> pedirUrl(String token, String alvo, String id, String tipo, int tamanho, int status) {
        return given().auth().oauth2(token).contentType(ContentType.JSON)
                .body(Map.of("alvo", alvo, "id", id, "contentType", tipo, "tamanhoBytes", tamanho))
                .post("/v1/salao/fotos/upload-url").then().statusCode(status).extract().path("");
    }

    static int enviar(Map<String, Object> up, byte[] bytes) throws Exception {
        HttpRequest put = HttpRequest.newBuilder(URI.create((String) up.get("uploadUrl")))
                .header("Content-Type", (String) up.get("contentType"))
                .PUT(HttpRequest.BodyPublishers.ofByteArray(bytes)).build();
        return HttpClient.newHttpClient().send(put, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    @Test
    void fotoDoProfissionalAparecePraEquipeEPraPaginaPublica() throws Exception {
        String rafael = idMembro(master, "Rafael Souza");
        Map<String, Object> up = pedirUrl(master, "MEMBRO", rafael, "image/png", PNG.length, 200);
        assertEquals(200, enviar(up, PNG));

        String url = given().auth().oauth2(master).contentType(ContentType.JSON).body(Map.of("key", up.get("key")))
                .put("/v1/salao/membros/" + rafael + "/foto").then().statusCode(200).extract().path("fotoUrl");
        HttpResponse<byte[]> lida = HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(url)).build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, lida.statusCode());
        assertEquals(PNG.length, lida.body().length);

        given().get("/v1/publico/saloes/studio-demo").then().statusCode(200)
                .body("profissionais.find { it.nome == 'Rafael Souza' }.fotoUrl", startsWith("http"))
                .body("profissionais.find { it.nome == 'Rafael Souza' }.bio", containsString("Barbeiro"));

        // Profissional muda a própria apresentação, mas não a foto de outra pessoa.
        String prof1 = login("prof1");
        given().auth().oauth2(prof1).contentType(ContentType.JSON).body(Map.of("bio", "Degradê e barba."))
                .put("/v1/salao/membros/" + rafael + "/bio").then().statusCode(200).body("bio", is("Degradê e barba."));
        pedirUrl(prof1, "MEMBRO", idMembro(prof1, "Carla Mendes"), "image/png", PNG.length, 403);

        given().auth().oauth2(master).delete("/v1/salao/membros/" + rafael + "/foto").then().statusCode(204);
        given().auth().oauth2(master).get("/v1/salao/equipe").then()
                .body("membros.find { it.nome == 'Rafael Souza' }.fotoUrl", nullValue());
    }

    @Test
    void fotoDoClienteEValidacoes() throws Exception {
        List<Map<String, Object>> l = given().auth().oauth2(master).get("/v1/salao/crm/clientes").then().extract().path("");
        String camila = (String) l.stream().filter(c -> "Camila Torres".equals(c.get("nome"))).findFirst().orElseThrow().get("id");

        // Tipo e tamanho são barrados antes de assinar.
        pedirUrl(master, "CLIENTE", camila, "image/svg+xml", 100, 422);
        pedirUrl(master, "CLIENTE", camila, "image/png", 6 * 1024 * 1024, 422);

        Map<String, Object> up = pedirUrl(master, "CLIENTE", camila, "image/png", PNG.length, 200);
        // Confirmar antes de enviar: a foto não existe ainda.
        given().auth().oauth2(master).contentType(ContentType.JSON).body(Map.of("key", up.get("key")))
                .put("/v1/salao/crm/clientes/" + camila + "/foto").then().statusCode(422).body("erro", is("foto_nao_enviada"));
        assertEquals(200, enviar(up, PNG));
        // Uma chave de outro cadastro não vale para este.
        given().auth().oauth2(master).contentType(ContentType.JSON).body(Map.of("key", up.get("key")))
                .put("/v1/salao/membros/" + idMembro(master, "Carla Mendes") + "/foto").then().statusCode(422);

        given().auth().oauth2(master).contentType(ContentType.JSON).body(Map.of("key", up.get("key")))
                .put("/v1/salao/crm/clientes/" + camila + "/foto").then().statusCode(200).body("fotoUrl", startsWith("http"));
        given().auth().oauth2(master).get("/v1/salao/crm/clientes/" + camila).then().statusCode(200)
                .body("resumo.fotoUrl", startsWith("http"));
    }
}
