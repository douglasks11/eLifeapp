package br.com.elife.controller;

import br.com.elife.auth.UsuarioAtual;
import br.com.elife.dto.request.AdminSalaoRequest;
import br.com.elife.dto.response.*;
import br.com.elife.service.AdminServiceInterface;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;

import java.util.UUID;

/** Backoffice do sistema. A permissão SYSTEM_ADMIN é conferida no banco a cada chamada, no AdminService. */
@Path("/v1/admin")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Authenticated
public class AdminController {

    @Inject
    UsuarioAtual usuario;
    @Inject
    AdminServiceInterface admin;

    @GET
    @Path("/resumo")
    @RunOnVirtualThread
    @Operation(summary = "[SYSTEM_ADMIN] Números do sistema, salões por estado e evolução em 12 meses")
    public AdminResumoResponse resumo() {
        return admin.resumo(usuario.sub());
    }

    @GET
    @Path("/saloes")
    @RunOnVirtualThread
    @Operation(summary = "[SYSTEM_ADMIN] Salões, com busca por nome, cidade ou dono e filtro por região")
    public AdminPaginaResponse<AdminSalaoResponse> saloes(@QueryParam("busca") String busca, @QueryParam("regiao") String regiao,
                                                          @QueryParam("pagina") @DefaultValue("0") int pagina) {
        return admin.saloes(usuario.sub(), busca, regiao, pagina);
    }

    @GET
    @Path("/saloes/{id}")
    @RunOnVirtualThread
    @Operation(summary = "[SYSTEM_ADMIN] Um salão")
    public AdminSalaoResponse salao(@PathParam("id") UUID id) {
        return admin.salao(usuario.sub(), id);
    }

    @PUT
    @Path("/saloes/{id}")
    @RunOnVirtualThread
    @Operation(summary = "[SYSTEM_ADMIN] Muda nome, telefone, cidade e UF (o link do salão não muda)")
    public AdminSalaoResponse atualizarSalao(@PathParam("id") UUID id, @Valid AdminSalaoRequest request) {
        return admin.atualizarSalao(usuario.sub(), id, request);
    }

    @DELETE
    @Path("/saloes/{id}")
    @RunOnVirtualThread
    @Operation(summary = "[SYSTEM_ADMIN] Exclui o salão e tudo dele. confirmacao = nome do salão")
    public void excluirSalao(@PathParam("id") UUID id, @QueryParam("confirmacao") String confirmacao) {
        admin.excluirSalao(usuario.sub(), id, confirmacao);
    }

    @GET
    @Path("/clientes")
    @RunOnVirtualThread
    @Operation(summary = "[SYSTEM_ADMIN] Clientes e os salões que cada um usa; salaoId filtra os de um salão")
    public AdminPaginaResponse<AdminClienteResponse> clientes(@QueryParam("busca") String busca, @QueryParam("salaoId") UUID salaoId,
                                                              @QueryParam("pagina") @DefaultValue("0") int pagina) {
        return admin.clientes(usuario.sub(), busca, salaoId, pagina);
    }

    @GET
    @Path("/contas")
    @RunOnVirtualThread
    @Operation(summary = "[SYSTEM_ADMIN] Contas que já entraram no app")
    public AdminPaginaResponse<AdminContaResponse> contas(@QueryParam("busca") String busca,
                                                          @QueryParam("excluidas") @DefaultValue("false") boolean excluidas,
                                                          @QueryParam("pagina") @DefaultValue("0") int pagina) {
        return admin.contas(usuario.sub(), busca, excluidas, pagina);
    }

    @DELETE
    @Path("/contas/{id}")
    @RunOnVirtualThread
    @Operation(summary = "[SYSTEM_ADMIN] Exclui a conta no elifee e barra o mesmo login (o Casdoor não é alterado)")
    public void excluirConta(@PathParam("id") UUID id) {
        admin.excluirConta(usuario.sub(), id);
    }

    @POST
    @Path("/contas/{id}/liberar")
    @RunOnVirtualThread
    @Operation(summary = "[SYSTEM_ADMIN] Deixa uma conta excluída entrar de novo, do zero")
    public void liberarConta(@PathParam("id") UUID id) {
        admin.liberarConta(usuario.sub(), id);
    }
}
