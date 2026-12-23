package br.com.elife;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static br.com.elife.FluxoCatalogoJornadaTest.login;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class FluxoCrmTest {

    String master;

    @BeforeEach
    void preparar() {
        given().post("/v1/demo/reset").then().statusCode(200);
        master = login("master");
    }

    String idCliente(String nome) {
        List<Map<String, Object>> l = given().auth().oauth2(master).get("/v1/salao/crm/clientes").then().statusCode(200)
                .extract().path("");
        return (String) l.stream().filter(c -> nome.equals(c.get("nome"))).findFirst().orElseThrow().get("id");
    }

    @Test
    void segmentosEResumos() {
        given().auth().oauth2(master).get("/v1/salao/crm/segmentos").then().statusCode(200)
                .body("find { it.chave == 'retorno' }.clientes.nome", hasItem("Isabela Martins"))
                .body("find { it.chave == 'sumidos' }.clientes.nome", hasItems("João Pedro Lima", "Larissa Costa", "Otávio Ramos"))
                .body("find { it.chave == 'sumidos' }.clientes.find { it.nome == 'Otávio Ramos' }.aceitaMensagens", is(false))
                .body("find { it.chave == 'aniversario' }.clientes.nome", hasItem("Isabela Martins"))
                .body("find { it.chave == 'vip' }.clientes.nome", hasItems("Isabela Martins", "Marcos Vieira"))
                .body("find { it.chave == 'vip' }.clientes.size()", lessThan(5))
                .body("find { it.chave == 'faltosos' }.clientes.nome", hasItem("Natália Souza"))
                .body("find { it.chave == 'retorno' }.mensagem", containsString("{servico}"));

        given().auth().oauth2(master).get("/v1/salao/crm/clientes").then().statusCode(200)
                .body("find { it.nome == 'Marcos Vieira' }.visitas", is(12))
                .body("find { it.nome == 'Marcos Vieira' }.frequenciaDias", is(14))
                .body("find { it.nome == 'Marcos Vieira' }.profissionalPreferido", is("Rafael Souza"))
                .body("find { it.nome == 'Natália Souza' }.faltas", is(3));
        // Profissional também vê a base de clientes do salão.
        given().auth().oauth2(login("prof2")).get("/v1/salao/crm/clientes").then().statusCode(200).body("size()", greaterThan(10));
    }

    @Test
    void fichaCuidadosComConsentimentoEEtiquetas() {
        String camila = idCliente("Camila Torres");
        given().auth().oauth2(master).get("/v1/salao/crm/clientes/" + camila).then().statusCode(200)
                .body("cuidados", containsString("amônia"))
                .body("cuidadosConsentidoEm", notNullValue())
                .body("historico.size()", greaterThan(0));

        String otavio = idCliente("Otávio Ramos");
        Map<String, Object> dados = new HashMap<>(Map.of("nome", "Otávio Ramos", "telefone", "(11) 90000-0014",
                "etiquetas", List.of("VIP", " VIP ", "Barba"), "aceitaMensagens", true,
                "cuidados", "Pele sensível: sem lâmina", "dataNascimento", "1990-05-20", "comoConheceu", "INSTAGRAM"));
        given().auth().oauth2(master).contentType(ContentType.JSON).body(dados)
                .put("/v1/salao/crm/clientes/" + otavio).then().statusCode(422).body("erro", is("consentimento_obrigatorio"));
        dados.put("consentimentoCuidados", true);
        given().auth().oauth2(master).contentType(ContentType.JSON).body(dados)
                .put("/v1/salao/crm/clientes/" + otavio).then().statusCode(200)
                .body("resumo.etiquetas", contains("VIP", "Barba"))
                .body("resumo.aceitaMensagens", is(true))
                .body("cuidadosConsentidoEm", notNullValue());
        // Tirar os cuidados apaga também o registro de consentimento.
        dados.put("cuidados", "");
        given().auth().oauth2(master).contentType(ContentType.JSON).body(dados)
                .put("/v1/salao/crm/clientes/" + otavio).then().statusCode(200)
                .body("cuidados", nullValue()).body("cuidadosConsentidoEm", nullValue());
    }

    @Test
    void anotacoesComPermissao() {
        String bruno = idCliente("Bruno Carvalho");
        String rafael = login("prof1");
        String notaId = given().auth().oauth2(rafael).contentType(ContentType.JSON).body(Map.of("texto", "Usa pomada efeito matte"))
                .post("/v1/salao/crm/clientes/" + bruno + "/notas").then().statusCode(200)
                .body("notas[0].texto", is("Usa pomada efeito matte"))
                .body("notas[0].autorNome", is("Rafael Souza"))
                .body("notas[0].podeApagar", is(true))
                .extract().path("notas[0].id");
        given().auth().oauth2(login("prof2")).delete("/v1/salao/crm/notas/" + notaId).then().statusCode(403);
        given().auth().oauth2(master).delete("/v1/salao/crm/notas/" + notaId).then().statusCode(204);
    }

    @Test
    void autorizacaoDeMensagensPeloLink() {
        List<Map<String, Object>> profs = given().get("/v1/publico/saloes/studio-demo").then().extract().path("profissionais");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> sv = (List<Map<String, Object>>) profs.stream()
                .filter(p -> "Juliana Lima".equals(p.get("nome"))).findFirst().orElseThrow().get("servicos");
        LocalDate segunda = LocalDate.now(ZoneId.of("America/Sao_Paulo")).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        given().contentType(ContentType.JSON).body(Map.of("servicoId", FluxoAgendaTest.idDe(sv, "Manicure"),
                        "inicio", segunda + "T09:00", "nome", "Renata Alves", "telefone", "(11) 95555-0000", "aceitaMensagens", true))
                .post("/v1/publico/saloes/studio-demo/agendamentos").then().statusCode(201);
        given().auth().oauth2(master).get("/v1/salao/crm/clientes").then()
                .body("find { it.nome == 'Renata Alves' }.aceitaMensagens", is(true))
                .body("find { it.nome == 'Renata Alves' }.proximo", notNullValue());
    }
}
