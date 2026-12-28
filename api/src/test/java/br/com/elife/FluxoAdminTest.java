package br.com.elife;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static br.com.elife.FluxoCatalogoJornadaTest.login;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

/** Backoffice: só SYSTEM_ADMIN entra, enxerga todos os salões e faz a manutenção. */
@QuarkusTest
class FluxoAdminTest {

    String admin;

    @BeforeEach
    void preparar() {
        given().post("/v1/demo/reset").then().statusCode(200);
        admin = login("admin");
    }

    RequestSpecification comAdmin() {
        return given().auth().oauth2(admin).contentType(ContentType.JSON);
    }

    /** Conta real (Casdoor) dona de um salão novo; devolve {token, salaoId}. */
    String[] novoSalao(String nome, String uf) {
        String sub = UUID.randomUUID().toString();
        String token = TokensCasdoor.acesso(sub, "Dona " + nome, sub + "@exemplo.com");
        String id = given().auth().oauth2(token).contentType(ContentType.JSON)
                .body(Map.of("nome", nome, "publico", "UNISSEX", "cidade", "Recife", "uf", uf))
                .post("/v1/saloes").then().statusCode(200).extract().path("salao.id");
        return new String[]{token, id};
    }

    String idConta(String busca) {
        return comAdmin().queryParam("busca", busca).get("/v1/admin/contas").then().statusCode(200)
                .body("total", is(1)).extract().path("itens[0].id");
    }

    @Test
    void soSystemAdminEntra() {
        given().get("/v1/admin/resumo").then().statusCode(401);
        for (String persona : List.of("master", "prof1", "cliente")) {
            String t = login(persona);
            given().auth().oauth2(t).get("/v1/me").then().body("sistemaAdmin", is(false));
            for (String rota : List.of("resumo", "saloes", "clientes", "contas", "saloes/" + UUID.randomUUID())) {
                given().auth().oauth2(t).get("/v1/admin/" + rota).then().statusCode(403);
            }
            given().auth().oauth2(t).delete("/v1/admin/saloes/" + UUID.randomUUID() + "?confirmacao=x").then().statusCode(403);
            given().auth().oauth2(t).delete("/v1/admin/contas/" + UUID.randomUUID()).then().statusCode(403);
            given().auth().oauth2(t).contentType(ContentType.JSON).post("/v1/admin/contas/" + UUID.randomUUID() + "/liberar").then().statusCode(403);
            given().auth().oauth2(t).contentType(ContentType.JSON).body(Map.of("nome", "X")).put("/v1/admin/saloes/" + UUID.randomUUID()).then().statusCode(403);
        }
        // Usar o e-mail do admin em outra conta não dá a permissão.
        String impostor = TokensCasdoor.acesso("impostor", "Sofia Prado", "sofia@exemplo.com");
        given().auth().oauth2(impostor).get("/v1/me").then().statusCode(200).body("sistemaAdmin", is(false));
        given().auth().oauth2(impostor).get("/v1/admin/resumo").then().statusCode(403);

        given().auth().oauth2(admin).get("/v1/me").then().body("sistemaAdmin", is(true)).body("papel", nullValue());
    }

    @Test
    void numerosRegioesEBuscas() {
        String nome = "Salão Admin " + UUID.randomUUID().toString().substring(0, 6);
        String[] s = novoSalao(nome, "PE");
        // A mesma pessoa da Ana (demo), com o telefone escrito de outro jeito, vira cliente do segundo salão.
        int antes = comAdmin().get("/v1/admin/resumo").then().extract().path("numeros.clientes");
        given().auth().oauth2(s[0]).contentType(ContentType.JSON).body(Map.of("nome", "Ana R.", "telefone", "+55 11 90000-0001"))
                .post("/v1/salao/clientes").then().statusCode(201);

        comAdmin().get("/v1/admin/resumo").then().statusCode(200)
                .body("numeros.saloes", greaterThanOrEqualTo(2)).body("numeros.clientes", is(antes))
                .body("numeros.clientesMaisDeUmSalao", greaterThanOrEqualTo(1)).body("numeros.agendamentos", greaterThan(0))
                .body("meses", hasSize(12)).body("meses[11].mes", is(LocalDate.now().toString().substring(0, 7)))
                .body("estados.find { it.uf == 'PE' }.regiao", is("Nordeste"))
                .body("estados.find { it.uf == 'SP' }.regiao", is("Sudeste"))
                .body("problemaFotos", nullValue());

        comAdmin().queryParam("busca", nome).queryParam("regiao", "Nordeste").get("/v1/admin/saloes").then()
                .body("total", is(1)).body("itens[0].clientes", is(1)).body("itens[0].masterNome", is("Dona " + nome));
        comAdmin().queryParam("busca", nome).queryParam("regiao", "Sul").get("/v1/admin/saloes").then().body("total", is(0));

        // Quais salões o cliente usa, e quais clientes o salão tem.
        comAdmin().queryParam("busca", "11900000001").get("/v1/admin/clientes").then().body("total", is(1))
                .body("itens[0].saloes.nome", hasItems("Studio Demo elifee", nome));
        comAdmin().queryParam("salaoId", s[1]).get("/v1/admin/clientes").then().body("total", is(1)).body("itens[0].nome", is("Ana R."));
    }

    @Test
    void renomeiaEExcluiSalao() {
        String nome = "Salão Apagar " + UUID.randomUUID().toString().substring(0, 6);
        String[] s = novoSalao(nome, "PE");
        String rota = "/v1/admin/saloes/" + s[1];
        String slug = comAdmin().get(rota).then().statusCode(200).extract().path("slug");

        comAdmin().body(Map.of("nome", "")).put(rota).then().statusCode(400);
        comAdmin().body(Map.of("nome", "Novo nome", "cidade", "Curitiba", "uf", "PR")).put(rota).then().statusCode(200)
                .body("nome", is("Novo nome")).body("slug", is(slug)).body("uf", is("PR"));
        given().get("/v1/publico/saloes/" + slug).then().body("nome", is("Novo nome")).body("publico", is("UNISSEX"));

        comAdmin().queryParam("confirmacao", nome).delete(rota).then().statusCode(422).body("erro", is("confirmacao"));
        comAdmin().queryParam("confirmacao", "novo nome").delete(rota).then().statusCode(204);
        comAdmin().get(rota).then().statusCode(404);
        given().auth().oauth2(s[0]).get("/v1/me").then().statusCode(200).body("papel", nullValue());

        // Salão com agenda, serviços, cupons e fidelidade também sai inteiro.
        String demo = comAdmin().queryParam("busca", "studio-demo").get("/v1/admin/saloes").then().extract().path("itens[0].id");
        comAdmin().queryParam("confirmacao", "Studio Demo elifee").delete("/v1/admin/saloes/" + demo).then().statusCode(204);
        given().get("/v1/publico/saloes/studio-demo").then().statusCode(404);
    }

    @Test
    void excluiELiberaConta() {
        comAdmin().delete("/v1/admin/contas/" + idConta("carla@exemplo.com")).then().statusCode(422).body("erro", is("conta_master"));
        comAdmin().delete("/v1/admin/contas/" + idConta("rafael@exemplo.com")).then().statusCode(422).body("erro", is("profissional_com_agenda"));
        comAdmin().delete("/v1/admin/contas/" + idConta("juliana@exemplo.com")).then().statusCode(204);
        given().auth().oauth2(login("master")).get("/v1/salao/equipe").then().body("membros", hasSize(2));

        // Cliente: a conta sai, a ficha continua com o salão.
        String cliente = login("cliente");
        given().auth().oauth2(cliente).get("/v1/me").then().statusCode(200);
        String id = idConta("ana@exemplo.com");
        comAdmin().delete("/v1/admin/contas/" + id).then().statusCode(204);
        given().auth().oauth2(cliente).get("/v1/me").then().statusCode(422).body("erro", is("conta_excluida"));
        given().auth().oauth2(cliente).contentType(ContentType.JSON).body(Map.of("nome", "Outro", "publico", "UNISSEX"))
                .post("/v1/saloes").then().statusCode(422).body("erro", is("conta_excluida"));
        given().auth().oauth2(cliente).get("/v1/meus-agendamentos").then().statusCode(200).body("", hasSize(0));
        given().auth().oauth2(login("master")).get("/v1/salao/crm/clientes").then().body("nome", hasItem("Ana Ribeiro"));

        comAdmin().queryParam("excluidas", true).get("/v1/admin/contas").then()
                .body("itens.find { it.id == '" + id + "' }.nome", nullValue()).body("itens.id", hasItem(id));
        comAdmin().post("/v1/admin/contas/" + id + "/liberar").then().statusCode(204);
        given().auth().oauth2(cliente).get("/v1/me").then().statusCode(200);

        comAdmin().delete("/v1/admin/contas/" + idConta("sofia@exemplo.com")).then().statusCode(422).body("erro", is("conta_admin"));
    }
}
