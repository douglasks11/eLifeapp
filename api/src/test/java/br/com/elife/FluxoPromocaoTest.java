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
class FluxoPromocaoTest {

    static final String SLUG = "/v1/publico/saloes/studio-demo";
    String master, manicure;
    LocalDate segunda;

    @BeforeEach
    void preparar() {
        given().post("/v1/demo/reset").then().statusCode(200);
        master = login("master");
        List<Map<String, Object>> profs = given().get(SLUG).then().statusCode(200).extract().path("profissionais");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> servicosJuliana = (List<Map<String, Object>>) profs.stream()
                .filter(p -> "Juliana Lima".equals(p.get("nome"))).findFirst().orElseThrow().get("servicos");
        manicure = FluxoAgendaTest.idDe(servicosJuliana, "Manicure");
        segunda = LocalDate.now(ZoneId.of("America/Sao_Paulo")).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    }

    Map<String, Object> cupom(String codigo, String tipo, int valor) {
        Map<String, Object> m = new HashMap<>();
        m.put("codigo", codigo);
        m.put("tipo", tipo);
        m.put("valor", valor);
        return m;
    }

    Map<String, Object> validar(String codigo, String telefone) {
        return Map.of("codigo", codigo, "servicoId", manicure, "inicio", segunda + "T09:00", "telefone", telefone);
    }

    String idCliente(String nome) {
        List<Map<String, Object>> l = given().auth().oauth2(master).get("/v1/salao/crm/clientes").then().statusCode(200)
                .extract().path("");
        return (String) l.stream().filter(c -> nome.equals(c.get("nome"))).findFirst().orElseThrow().get("id");
    }

    @Test
    void cuponsPersonalizadosComRegras() {
        given().auth().oauth2(master).get("/v1/salao/cupons").then().statusCode(200)
                .body("codigo", hasItems("BEMVINDA15", "TERCAQUARTA", "NATAL30", "INDICOU10"))
                .body("find { it.codigo == 'INDICOU10' }.situacao", is("PAUSADO"));
        given().auth().oauth2(login("prof1")).get("/v1/salao/cupons").then().statusCode(403);

        // Cupom só para unhas, com código digitado em minúsculas.
        Map<String, Object> unhas = cupom("unhas10", "PERCENTUAL", 10);
        unhas.put("categorias", List.of("UNHAS"));
        unhas.put("cor", "CORAL");
        String id = given().auth().oauth2(master).contentType(ContentType.JSON).body(unhas)
                .post("/v1/salao/cupons").then().statusCode(201)
                .body("codigo", is("UNHAS10")).body("situacao", is("ATIVO")).extract().path("id");
        given().auth().oauth2(master).contentType(ContentType.JSON).body(unhas)
                .post("/v1/salao/cupons").then().statusCode(422).body("erro", is("codigo_em_uso"));
        given().auth().oauth2(master).contentType(ContentType.JSON).body(cupom("DEMAIS", "PERCENTUAL", 150))
                .post("/v1/salao/cupons").then().statusCode(422).body("erro", is("valor_invalido"));

        // Prévia no link: R$ 40,00 - 10% = R$ 36,00.
        given().contentType(ContentType.JSON).body(validar("Unhas10", "(11) 97777-1234")).post(SLUG + "/cupom").then()
                .statusCode(200).body("descontoCentavos", is(400)).body("precoFinalCentavos", is(3600));
        // Regras: dia da semana, valor mínimo, primeira visita e pausado.
        given().contentType(ContentType.JSON).body(validar("TERCAQUARTA", "(11) 97777-1234")).post(SLUG + "/cupom").then()
                .statusCode(422).body("mensagem", containsString("terça e quarta"));
        given().contentType(ContentType.JSON).body(validar("NATAL30", "(11) 97777-1234")).post(SLUG + "/cupom").then()
                .statusCode(422).body("mensagem", containsString("a partir de"));
        given().contentType(ContentType.JSON).body(validar("BEMVINDA15", "(11) 97777-1234")).post(SLUG + "/cupom").then()
                .statusCode(200).body("descontoCentavos", is(600));
        given().contentType(ContentType.JSON).body(validar("BEMVINDA15", "(11) 90000-0001")).post(SLUG + "/cupom").then()
                .statusCode(422).body("mensagem", containsString("primeira visita"));
        given().contentType(ContentType.JSON).body(validar("INDICOU10", "(11) 97777-1234")).post(SLUG + "/cupom").then()
                .statusCode(422).body("erro", is("cupom_invalido"));

        // Agenda com cupom: o valor cobrado já vem com desconto.
        given().contentType(ContentType.JSON).body(Map.of("servicoId", manicure, "inicio", segunda + "T09:00",
                        "nome", "Paula Reis", "telefone", "(11) 97777-1234", "cupom", "unhas10"))
                .post(SLUG + "/agendamentos").then().statusCode(201)
                .body("precoCentavos", is(3600)).body("descontoCentavos", is(400)).body("cupomCodigo", is("UNHAS10"));
        given().auth().oauth2(master).get("/v1/salao/cupons").then()
                .body("find { it.codigo == 'UNHAS10' }.usos", is(1))
                .body("find { it.codigo == 'UNHAS10' }.descontoTotalCentavos", is(400));
        // Cupom inválido não agenda nem cadastra cliente.
        given().contentType(ContentType.JSON).body(Map.of("servicoId", manicure, "inicio", segunda + "T10:00",
                        "nome", "Rita Alves", "telefone", "(11) 96666-1234", "cupom", "NAOEXISTE"))
                .post(SLUG + "/agendamentos").then().statusCode(422);

        // Usado não apaga (fica no histórico); pausar funciona.
        given().auth().oauth2(master).delete("/v1/salao/cupons/" + id).then().statusCode(422).body("erro", is("cupom_usado"));
        unhas.put("ativo", false);
        given().auth().oauth2(master).contentType(ContentType.JSON).body(unhas)
                .put("/v1/salao/cupons/" + id).then().statusCode(200).body("situacao", is("PAUSADO"));
        String novo = given().auth().oauth2(master).contentType(ContentType.JSON).body(cupom("APAGAR", "VALOR", 500))
                .post("/v1/salao/cupons").then().statusCode(201).extract().path("id");
        given().auth().oauth2(master).delete("/v1/salao/cupons/" + novo).then().statusCode(204);
    }

    @Test
    void fidelidadeConfiguravelEmitePremio() {
        given().auth().oauth2(master).get("/v1/salao/fidelidade").then().statusCode(200)
                .body("ativo", is(true)).body("visitas", is(5))
                .body("premiosEmitidos", greaterThanOrEqualTo(4))
                .body("pertos.size()", greaterThan(0));
        given().get(SLUG).then().body("fidelidade.visitas", is(5));

        // Marcos tem 12 visitas: 2 prêmios e 2 carimbos. O prêmio é pessoal.
        String marcos = idCliente("Marcos Vieira");
        String codigo = given().auth().oauth2(master).get("/v1/salao/crm/clientes/" + marcos + "/fidelidade").then()
                .statusCode(200).body("premios.size()", is(2)).body("carimbos", is(2))
                .extract().path("premios[0].codigo");
        given().auth().oauth2(master).contentType(ContentType.JSON)
                .body(Map.of("codigo", codigo, "servicoId", manicure, "inicio", segunda + "T09:00", "clienteId", marcos))
                .post("/v1/salao/cupons/validar").then().statusCode(200).body("descontoCentavos", is(1200));
        given().auth().oauth2(master).contentType(ContentType.JSON)
                .body(Map.of("codigo", codigo, "servicoId", manicure, "inicio", segunda + "T09:00", "clienteId", idCliente("Ana Ribeiro")))
                .post("/v1/salao/cupons/validar").then().statusCode(422).body("mensagem", containsString("pessoal"));
        // Prêmios não aparecem na lista de cupons manuais.
        given().auth().oauth2(master).get("/v1/salao/cupons").then().body("codigo", not(hasItem(codigo)));

        // Programa reconfigurado: a cada 2 visitas, R$ 15. Só o master configura.
        Map<String, Object> prog = Map.of("ativo", true, "nome", "Clube da Juliana", "visitas", 2, "tipo", "VALOR",
                "valor", 1500, "validadeDias", 30, "contaDesde", segunda.toString());
        given().auth().oauth2(login("prof2")).contentType(ContentType.JSON).body(prog).put("/v1/salao/fidelidade").then().statusCode(403);
        given().auth().oauth2(master).contentType(ContentType.JSON).body(prog).put("/v1/salao/fidelidade").then()
                .statusCode(200).body("nome", is("Clube da Juliana"));

        // Nova cliente com conta: 1ª visita concluída = 1 carimbo; 2ª = prêmio.
        String conta = TokensCasdoor.acesso("u-paula", "Paula Reis", "paula@exemplo.com");
        String t1 = given().auth().oauth2(conta).contentType(ContentType.JSON).body(Map.of("servicoId", manicure, "inicio", segunda + "T09:00",
                "nome", "Paula Reis", "telefone", "(11) 97777-1234")).post(SLUG + "/agendamentos").then().statusCode(201)
                .body("cartao.carimbos", is(0)).body("cartao.visitas", is(2)).extract().path("token");
        String t2 = given().auth().oauth2(conta).contentType(ContentType.JSON).body(Map.of("servicoId", manicure, "inicio", segunda + "T10:00",
                "nome", "Paula Reis", "telefone", "(11) 97777-1234")).post(SLUG + "/agendamentos").then().statusCode(201)
                .extract().path("token");
        String paula = idCliente("Paula Reis");
        List<Map<String, Object>> ags = given().auth().oauth2(master).queryParam("de", segunda.toString()).get("/v1/salao/agenda")
                .then().extract().path("agendamentos.findAll { it.clienteNome == 'Paula Reis' }");
        given().auth().oauth2(master).contentType(ContentType.JSON).body(Map.of("status", "CONCLUIDO"))
                .patch("/v1/salao/agendamentos/" + ags.get(0).get("id") + "/status").then().statusCode(200);
        given().auth().oauth2(conta).get("/v1/publico/agendamentos/" + t1).then().body("cartao.carimbos", is(1)).body("cartao.premios.size()", is(0));
        given().auth().oauth2(master).contentType(ContentType.JSON).body(Map.of("status", "CONCLUIDO"))
                .patch("/v1/salao/agendamentos/" + ags.get(1).get("id") + "/status").then().statusCode(200);
        given().auth().oauth2(master).get("/v1/salao/crm/clientes/" + paula + "/fidelidade").then()
                .body("carimbos", is(0)).body("premios.size()", is(1)).body("premios[0].valor", is(1500))
                .body("premios[0].usado", is(false));
        String premio = given().auth().oauth2(conta).get("/v1/publico/agendamentos/" + t2).then()
                .body("cartao.premios[0].codigo", startsWith("FIEL-")).extract().path("cartao.premios[0].codigo");

        // O telefone não prova quem é: sem a conta dela, nem cartão nem prêmio, mesmo com o link ou o código.
        String estranho = TokensCasdoor.acesso("u-estranho", "Estranho", "estranho@exemplo.com");
        given().get("/v1/publico/agendamentos/" + t2).then().statusCode(200).body("cartao", nullValue());
        given().auth().oauth2(estranho).get("/v1/publico/agendamentos/" + t2).then().statusCode(200).body("cartao", nullValue());
        given().contentType(ContentType.JSON).body(validar(premio, "(11) 97777-1234")).post(SLUG + "/cupom").then()
                .statusCode(422).body("mensagem", containsString("pessoal"));
        given().auth().oauth2(estranho).contentType(ContentType.JSON).body(validar(premio, "(11) 97777-1234")).post(SLUG + "/cupom").then()
                .statusCode(422).body("mensagem", containsString("pessoal"));
        given().contentType(ContentType.JSON).body(Map.of("servicoId", manicure, "inicio", segunda + "T11:00",
                "nome", "Estranho", "telefone", "(11) 90000-0012")).post(SLUG + "/agendamentos").then().statusCode(201)
                .body("cartao", nullValue());
        given().auth().oauth2(conta).contentType(ContentType.JSON).body(validar(premio, "(11) 97777-1234")).post(SLUG + "/cupom").then()
                .statusCode(200).body("descontoCentavos", is(1500));

        // Desligado: some da página pública.
        Map<String, Object> off = new HashMap<>(prog);
        off.put("ativo", false);
        given().auth().oauth2(master).contentType(ContentType.JSON).body(off).put("/v1/salao/fidelidade").then().statusCode(200);
        given().get(SLUG).then().body("fidelidade", nullValue());
    }
}
