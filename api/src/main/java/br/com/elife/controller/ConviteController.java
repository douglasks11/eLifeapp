package br.com.elife.controller;

import br.com.elife.auth.UsuarioAtual;
import br.com.elife.dto.response.ConvitePublicoResponse;
import br.com.elife.limite.Limite;
import br.com.elife.service.EquipeServiceInterface;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;

@Path("/v1/convites/{token}")
@Produces(MediaType.APPLICATION_JSON)
@Limite(max = 30, minutos = 1)
public class ConviteController {

    @Inject
    UsuarioAtual usuario;
    @Inject
    EquipeServiceInterface service;

    @GET
    @PermitAll
    @RunOnVirtualThread
    @Operation(summary = "Mostra o convite antes do aceite (público)")
    public ConvitePublicoResponse ver(@PathParam("token") String token) {
        return service.verConvite(token);
    }

    @POST
    @Path("/aceitar")
    @Authenticated
    @RunOnVirtualThread
    @Operation(summary = "Aceita o convite e entra no salão como PROFISSIONAL")
    public Response aceitar(@PathParam("token") String token) {
        service.aceitarConvite(usuario.sub(), usuario.nome(), usuario.email(), token);
        return Response.noContent().build();
    }
}
