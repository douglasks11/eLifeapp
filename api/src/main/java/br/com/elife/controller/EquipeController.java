package br.com.elife.controller;

import br.com.elife.auth.UsuarioAtual;
import br.com.elife.dto.request.AtualizarAtendeRequest;
import br.com.elife.dto.request.CriarConviteRequest;
import br.com.elife.dto.response.ConviteResponse;
import br.com.elife.dto.response.EquipeResponse;
import br.com.elife.dto.response.MembroResponse;
import br.com.elife.service.EquipeServiceInterface;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;

import java.util.UUID;

@Path("/v1/salao/equipe")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Authenticated
public class EquipeController {

    @Inject
    UsuarioAtual usuario;
    @Inject
    EquipeServiceInterface service;

    @GET
    @RunOnVirtualThread
    @Operation(summary = "Equipe do salão, convites pendentes (só master) e vagas restantes")
    public EquipeResponse equipe() {
        return service.equipe(usuario.sub());
    }

    @POST
    @Path("/convites")
    @RunOnVirtualThread
    @Operation(summary = "[Master] Convida um profissional; respeita o limite de profissionais")
    public Response convidar(@Valid CriarConviteRequest request) {
        ConviteResponse criado = service.convidar(usuario.sub(), request);
        return Response.status(Response.Status.CREATED).entity(criado).build();
    }

    @DELETE
    @Path("/convites/{id}")
    @RunOnVirtualThread
    @Operation(summary = "[Master] Cancela um convite pendente")
    public Response cancelarConvite(@PathParam("id") UUID id) {
        service.cancelarConvite(usuario.sub(), id);
        return Response.noContent().build();
    }

    @DELETE
    @Path("/membros/{id}")
    @RunOnVirtualThread
    @Operation(summary = "[Master] Remove um profissional e libera a vaga")
    public Response remover(@PathParam("id") UUID id) {
        service.removerProfissional(usuario.sub(), id);
        return Response.noContent().build();
    }

    @PATCH
    @Path("/membros/{id}/atende")
    @RunOnVirtualThread
    @Operation(summary = "[Master] Define se o membro tem agenda própria")
    public MembroResponse atende(@PathParam("id") UUID id, @Valid AtualizarAtendeRequest request) {
        return service.atualizarAtende(usuario.sub(), id, request.atende());
    }
}
