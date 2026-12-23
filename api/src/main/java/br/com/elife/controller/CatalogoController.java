package br.com.elife.controller;

import br.com.elife.auth.UsuarioAtual;
import br.com.elife.dto.request.ServicoRequest;
import br.com.elife.dto.response.ServicoResponse;
import br.com.elife.service.CatalogoServiceInterface;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;

import java.util.List;
import java.util.UUID;

@Path("/v1/salao/servicos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Authenticated
public class CatalogoController {

    @Inject
    UsuarioAtual usuario;
    @Inject
    CatalogoServiceInterface service;

    @GET
    @RunOnVirtualThread
    @Operation(summary = "Todos os serviços do salão")
    public List<ServicoResponse> doSalao() {
        return service.doSalao(usuario.sub());
    }

    @PUT
    @Path("/{id}")
    @RunOnVirtualThread
    @Operation(summary = "Atualiza um serviço")
    public ServicoResponse atualizar(@PathParam("id") UUID id, @Valid ServicoRequest request) {
        return service.atualizar(usuario.sub(), id, request);
    }

    @DELETE
    @Path("/{id}")
    @RunOnVirtualThread
    @Operation(summary = "Exclui um serviço sem agendamentos")
    public Response apagar(@PathParam("id") UUID id) {
        service.apagar(usuario.sub(), id);
        return Response.noContent().build();
    }
}
