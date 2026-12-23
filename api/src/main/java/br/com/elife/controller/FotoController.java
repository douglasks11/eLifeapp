package br.com.elife.controller;

import br.com.elife.auth.UsuarioAtual;
import br.com.elife.dto.request.FotoUploadRequest;
import br.com.elife.dto.response.FotoUploadResponse;
import br.com.elife.service.PerfilServiceInterface;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;

@Path("/v1/salao/fotos")
@Produces(MediaType.APPLICATION_JSON)
@Authenticated
public class FotoController {

    @Inject
    UsuarioAtual usuario;
    @Inject
    PerfilServiceInterface perfil;

    @POST
    @Path("/upload-url")
    @Consumes(MediaType.APPLICATION_JSON)
    @RunOnVirtualThread
    @Operation(summary = "URL pré-assinada para enviar a foto de um profissional ou cliente direto ao S3")
    public FotoUploadResponse urlDeEnvio(@Valid FotoUploadRequest request) {
        return perfil.urlDeEnvio(usuario.sub(), request);
    }
}
