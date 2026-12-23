package br.com.elife.controller;

import br.com.elife.auth.UsuarioAtual;
import br.com.elife.service.JornadaServiceInterface;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;

import java.util.UUID;

@Path("/v1/salao/bloqueios")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Authenticated
public class BloqueioController {

    @Inject
    UsuarioAtual usuario;
    @Inject
    JornadaServiceInterface service;

    @DELETE
    @Path("/{id}")
    @RunOnVirtualThread
    @Operation(summary = "Remove um bloqueio")
    public Response apagarBloqueio(@PathParam("id") UUID id) {
        service.apagarBloqueio(usuario.sub(), id);
        return Response.noContent().build();
    }
}
