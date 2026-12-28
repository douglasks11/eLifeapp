package br.com.elife;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class FluxoPublicoTest {

    static final String SLUG = "/v1/publico/saloes/studio-demo";
    String manicure;
    LocalDate segunda, hoje;

    @BeforeEach
    void preparar() {
        given().post("/v1/demo/reset").then().statusCode(200);
        List<Map<String, Object>> profs = given().get(SLUG).then().statusCode(200).extract().path("profissionais");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> servicosJuliana = (List<Map<String, Object>>) profs.stream()
                .filter(p -> "Juliana Lima".equals(p.get("nome"))).findFirst().orElseThrow().get("servicos");
        manicure = FluxoAgendaTest.idDe(servicosJuliana, "Manicure");
        hoje = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        segunda = hoje.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    }

    Map<String, Object> pedido(String hora) {
        return Map.of("servicoId", manicure, "inicio", segunda + "T" + hora, "nome", "Paula Reis", "telefone", "(11) 97777-1234");
    }

    @Test
    void paginaDiasEHorarios() {
        given().get(SLUG).then().statusCode(200)
                .body("nome", is("Studio Demo elifee"))
                .body("profissionais", hasSize(3))
                .body("profissionais[0].servicos.size()", greaterThan(0));
        given().queryParam("servicoId", manicure).get(SLUG + "/dias").then().statusCode(200)
                .body("size()", is(14))
                .body("livres.max()", greaterThan(0));
        given().queryParam("servicoId", manicure).queryParam("data", segunda.toString()).get(SLUG + "/horarios").then()
                .statusCode(200).body("horarios", hasItem("09:00"));
        given().get("/v1/publico/saloes/nao-existe").then().statusCode(404);
    }

    @Test
    void agendarVerECancelarPeloLink() {
        String token = given().contentType(ContentType.JSON).body(pedido("09:00"))
                .post(SLUG + "/agendamentos").then().statusCode(201)
                .body("status", is("AGENDADO"))
                .body("profissionalNome", is("Juliana Lima"))
                .body("podeCancelar", is(true))
                .extract().path("token");

        // Horário já tomado e horário fora da grade de 15 min.
        given().contentType(ContentType.JSON).body(pedido("09:00")).post(SLUG + "/agendamentos").then()
                .statusCode(422).body("erro", is("horario_indisponivel"));
        given().contentType(ContentType.JSON).body(pedido("10:05")).post(SLUG + "/agendamentos").then()
                .statusCode(422);
        // Telefone obrigatório e válido.
        given().contentType(ContentType.JSON)
                .body(Map.of("servicoId", manicure, "inicio", segunda + "T11:00", "nome", "X", "telefone", "123"))
                .post(SLUG + "/agendamentos").then().statusCode(400);

        // Aparece na agenda do salão como vindo do link.
        String master = FluxoCatalogoJornadaTest.login("master");
        given().auth().oauth2(master).queryParam("de", segunda.toString()).get("/v1/salao/agenda").then()
                .body("agendamentos.findAll { it.origem == 'LINK' }.clienteNome", hasItem("Paula Reis"));

        given().get("/v1/publico/agendamentos/" + token).then().statusCode(200).body("servicoNome", is("Manicure"));
        given().post("/v1/publico/agendamentos/" + token + "/cancelar").then().statusCode(200).body("status", is("CANCELADO"));
        given().post("/v1/publico/agendamentos/" + token + "/cancelar").then().statusCode(422);

        // Liberou o horário.
        given().queryParam("servicoId", manicure).queryParam("data", segunda.toString()).get(SLUG + "/horarios").then()
                .body("horarios", hasItem("09:00"));
    }

    @Test
    void antecedenciaMinimaEMeusAgendamentos() {
        String master = FluxoCatalogoJornadaTest.login("master");
        given().auth().oauth2(master).contentType(ContentType.JSON)
                .body(Map.of("antecedenciaMinHoras", 48, "antecedenciaMaxDias", 60))
                .put("/v1/salao/regras").then().statusCode(200);
        given().queryParam("servicoId", manicure).queryParam("data", hoje.toString()).get(SLUG + "/horarios").then()
                .body("horarios", empty());

        // Cliente logado: vincula ao cadastro dela e aparece em "meus agendamentos".
        String ana = FluxoCatalogoJornadaTest.login("cliente");
        given().auth().oauth2(ana).contentType(ContentType.JSON).body(pedido("10:00"))
                .post(SLUG + "/agendamentos").then().statusCode(201);
        given().auth().oauth2(ana).get("/v1/meus-agendamentos").then().statusCode(200)
                .body("servicoNome", hasItem("Manicure"));
    }

    @Test
    void contaNaoVeAgendamentoDeOutraPessoaComOMesmoTelefone() {
        // Alguém logado usa um telefone que o salão ainda não conhece; depois o dono do número agenda sem login.
        String outro = TokensCasdoor.acesso("u-outro", "Outro", "outro@exemplo.com");
        String dele = given().auth().oauth2(outro).contentType(ContentType.JSON).body(pedido("09:00"))
                .post(SLUG + "/agendamentos").then().statusCode(201).extract().path("token");
        String doDono = given().contentType(ContentType.JSON).body(pedido("10:00"))
                .post(SLUG + "/agendamentos").then().statusCode(201).extract().path("token");
        given().auth().oauth2(outro).get("/v1/meus-agendamentos").then().statusCode(200)
                .body("token", hasItem(dele)).body("token", not(hasItem(doDono)));
        // As duas pessoas ficam em fichas separadas.
        given().auth().oauth2(FluxoCatalogoJornadaTest.login("master")).get("/v1/salao/crm/clientes").then()
                .body("findAll { it.nome == 'Paula Reis' }.size()", is(2));
        // Sem login, de novo o mesmo telefone: reaproveita a ficha sem conta, não cria a terceira.
        given().contentType(ContentType.JSON).body(pedido("11:00")).post(SLUG + "/agendamentos").then().statusCode(201);
        given().auth().oauth2(FluxoCatalogoJornadaTest.login("master")).get("/v1/salao/crm/clientes").then()
                .body("findAll { it.nome == 'Paula Reis' }.size()", is(2));
    }
}
