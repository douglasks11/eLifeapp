package br.com.elife.controller;

import br.com.elife.auth.UsuarioAtual;
import br.com.elife.dto.request.AtualizarSalaoRequest;
import br.com.elife.dto.request.ClienteRequest;
import br.com.elife.dto.request.RegrasRequest;
import br.com.elife.dto.response.ClienteResponse;
import br.com.elife.dto.response.SalaoResponse;
import br.com.elife.service.AgendaServiceInterface;
import br.com.elife.service.ClienteServiceInterface;
import br.com.elife.service.ContaServiceInterface;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;

import java.util.List;

/**
 * Atenção: o JAX-RS escolhe a classe pelo @Path mais específico antes de olhar os métodos.
 * Por isso cada sub-recurso de /v1/salao tem a sua própria classe (equipe, servicos, membros/{id}, bloqueios…).
 */
@Path("/v1/salao")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Authenticated
public class SalaoController {

    @Inject
    UsuarioAtual usuario;
    @Inject
    ContaServiceInterface contas;
    @Inject
    ClienteServiceInterface clientes;
    @Inject
    AgendaServiceInterface agenda;

    @GET
        @RunOnVirtualThread
    @Operation(summary = "Dados do salão do usuário")
    public SalaoResponse salao() {
        return contas.salaoAtual(usuario.sub());
    }

    @PUT
        @RunOnVirtualThread
    @Operation(summary = "[Master] Atualiza os dados do salão")
    public SalaoResponse atualizarSalao(@Valid AtualizarSalaoRequest request) {
        return contas.atualizarSalao(usuario.sub(), request);
    }

    @PUT
    @Path("/regras")
    @RunOnVirtualThread
    @Operation(summary = "[Master] Antecedência mínima (horas) e máxima (dias) para o cliente agendar")
    public SalaoResponse atualizarRegras(@Valid RegrasRequest request) {
        return contas.atualizarRegras(usuario.sub(), request);
    }

    @GET
    @Path("/clientes")
    @RunOnVirtualThread
    @Operation(summary = "Clientes do salão")
    public List<ClienteResponse> clientes() {
        return clientes.listar(usuario.sub());
    }

    @POST
    @Path("/clientes")
    @RunOnVirtualThread
    @Operation(summary = "Cadastro rápido de cliente")
    public Response cadastrarCliente(@Valid ClienteRequest request) {
        return Response.status(Response.Status.CREATED).entity(agenda.cadastrarCliente(usuario.sub(), request)).build();
    }
}
