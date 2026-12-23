package br.com.elife.controller;

import br.com.elife.auth.UsuarioAtual;
import br.com.elife.dto.request.AgendamentoRequest;
import br.com.elife.dto.request.RemarcarRequest;
import br.com.elife.dto.request.StatusRequest;
import br.com.elife.dto.response.AgendamentoResponse;
import br.com.elife.service.AgendaServiceInterface;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;

import java.util.UUID;

@Path("/v1/salao/agendamentos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Authenticated
public class AgendamentoController {

    @Inject
    UsuarioAtual usuario;
    @Inject
    AgendaServiceInterface service;

    @POST
    @RunOnVirtualThread
    @Operation(summary = "Cria agendamento pelo painel (com cadastro rápido de cliente e encaixe opcional)")
    public Response criar(@Valid AgendamentoRequest request) {
        return Response.status(Response.Status.CREATED).entity(service.criar(usuario.sub(), request)).build();
    }

    @PATCH
    @Path("/{id}/horario")
    @RunOnVirtualThread
    @Operation(summary = "Remarca (novo horário e, opcionalmente, outro profissional)")
    public AgendamentoResponse remarcar(@PathParam("id") UUID id, @Valid RemarcarRequest request) {
        return service.remarcar(usuario.sub(), id, request);
    }

    @PATCH
    @Path("/{id}/status")
    @RunOnVirtualThread
    @Operation(summary = "Confirma, conclui, cancela, marca falta ou reabre")
    public AgendamentoResponse status(@PathParam("id") UUID id, @Valid StatusRequest request) {
        return service.mudarStatus(usuario.sub(), id, request.status());
    }
}
