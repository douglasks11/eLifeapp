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

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class FluxoAgendaTest {

    String master, prof1, idProf2, manicure, corte;
    LocalDate segunda, quarta;

    @BeforeEach
    void preparar() {
        given().post("/v1/demo/reset").then().statusCode(200);
        master = FluxoCatalogoJornadaTest.login("master");
        prof1 = FluxoCatalogoJornadaTest.login("prof1");
        idProf2 = given().auth().oauth2(FluxoCatalogoJornadaTest.login("prof2")).get("/v1/me").then().extract().path("membroId");
        List<Map<String, Object>> servicos = given().auth().oauth2(master).get("/v1/salao/membros/" + idProf2 + "/servicos")
                .then().extract().path("$");
        manicure = idDe(servicos, "Manicure");
        corte = idDe(servicos, "Corte feminino");
        LocalDate hoje = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        segunda = hoje.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        quarta = hoje.with(TemporalAdjusters.next(DayOfWeek.WEDNESDAY));
    }

    static String idDe(List<Map<String, Object>> l, String nome) {
        return l.stream().filter(m -> nome.equals(m.get("nome"))).findFirst().orElseThrow().get("id").toString();
    }

    Map<String, Object> pedido(String servico, String inicio, boolean encaixe) {
        Map<String, Object> m = new HashMap<>();
        m.put("membroId", idProf2);
        m.put("servicoId", servico);
        m.put("inicio", inicio);
        m.put("novoCliente", Map.of("nome", "Teste Silva", "telefone", "(11) 98888-7777"));
        m.put("encaixe", encaixe);
        return m;
    }

    @Test
    void agendaMostraColunasPorPapel() {
        given().auth().oauth2(master).queryParam("dias", 7).get("/v1/salao/agenda").then().statusCode(200)
                .body("membros", hasSize(3))
                .body("agendamentos.size()", greaterThan(5));
        given().auth().oauth2(prof1).queryParam("dias", 7).get("/v1/salao/agenda").then().statusCode(200)
                .body("membros", hasSize(1))
                .body("agendamentos.membroNome", everyItem(is("Rafael Souza")));
    }

    @Test
    void criarConflitoEncaixeJornadaEBloqueio() {
        String id = given().auth().oauth2(master).contentType(ContentType.JSON).body(pedido(corte, segunda + "T09:00", false))
                .post("/v1/salao/agendamentos").then().statusCode(201)
                .body("fim", is(segunda + "T10:00:00"))
                .body("fimOcupado", is(segunda + "T10:10:00"))
                .body("clienteNome", is("Teste Silva"))
                .extract().path("id");

        // Mesmo horário: o banco recusa.
        given().auth().oauth2(master).contentType(ContentType.JSON).body(pedido(manicure, segunda + "T09:30", false))
                .post("/v1/salao/agendamentos").then().statusCode(422).body("erro", is("horario_ocupado"));
        // Como encaixe, passa.
        given().auth().oauth2(master).contentType(ContentType.JSON).body(pedido(manicure, segunda + "T09:30", true))
                .post("/v1/salao/agendamentos").then().statusCode(201).body("encaixe", is(true));
        // Fora da jornada (Juliana sai às 18h).
        given().auth().oauth2(master).contentType(ContentType.JSON).body(pedido(manicure, segunda + "T18:00", false))
                .post("/v1/salao/agendamentos").then().statusCode(422).body("erro", is("fora_da_jornada"));
        // Curso da Juliana na quarta à tarde.
        given().auth().oauth2(master).contentType(ContentType.JSON).body(pedido(manicure, quarta + "T15:00", false))
                .post("/v1/salao/agendamentos").then().statusCode(422).body("erro", is("horario_bloqueado"));

        // Disponibilidade desconta o corte das 9h e o encaixe das 9:30 (ocupa até 10:20 com a limpeza).
        given().auth().oauth2(master).queryParam("membroId", idProf2).queryParam("servicoId", manicure)
                .queryParam("data", segunda.toString())
                .get("/v1/salao/agenda/disponibilidade").then().statusCode(200)
                .body("horarios", not(hasItem("09:00")))
                .body("horarios", not(hasItem("10:15")))
                .body("horarios", hasItem("10:30"))
                .body("horarios", not(hasItem("12:00")));

        // Rafael não mexe em agendamento da Juliana.
        given().auth().oauth2(prof1).contentType(ContentType.JSON).body(Map.of("status", "CANCELADO"))
                .patch("/v1/salao/agendamentos/" + id + "/status").then().statusCode(403);

        // Remarcar para a tarde.
        given().auth().oauth2(master).contentType(ContentType.JSON).body(Map.of("inicio", segunda + "T13:00"))
                .patch("/v1/salao/agendamentos/" + id + "/horario").then().statusCode(200)
                .body("inicio", is(segunda + "T13:00:00"));

        // Profissional com agenda futura não pode ser removido.
        given().auth().oauth2(master).delete("/v1/salao/equipe/membros/" + idProf2).then().statusCode(422)
                .body("erro", is("profissional_com_agenda"));

        given().auth().oauth2(master).contentType(ContentType.JSON).body(Map.of("status", "CANCELADO"))
                .patch("/v1/salao/agendamentos/" + id + "/status").then().statusCode(200).body("status", is("CANCELADO"));
    }
}
