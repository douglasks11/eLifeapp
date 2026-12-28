package br.com.elife.controller;

import br.com.elife.auth.UsuarioAtual;
import br.com.elife.dto.request.FundoRequest;
import br.com.elife.dto.response.SalaoResponse;
import br.com.elife.service.AparenciaServiceInterface;
import br.com.elife.storage.FotoStorage;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;

/** Como a página pública do salão aparece para o cliente. */
@Path("/v1/salao/aparencia")
@Produces(MediaType.APPLICATION_JSON)
@Authenticated
public class AparenciaController {

    @Inject
    UsuarioAtual usuario;
    @Inject
    AparenciaServiceInterface aparencia;

    @PUT
    @Path("/capa")
    @Consumes({FotoStorage.JPEG, FotoStorage.PNG, FotoStorage.WEBP})
    @RunOnVirtualThread
    @Operation(summary = "[Master] Envia a capa que aparece atrás do nome do salão")
    public SalaoResponse definirCapa(byte[] imagem) {
        return aparencia.definirCapa(usuario.sub(), imagem);
    }

    @DELETE
    @Path("/capa")
    @RunOnVirtualThread
    @Operation(summary = "[Master] Remove a capa")
    public SalaoResponse removerCapa() {
        return aparencia.removerCapa(usuario.sub());
    }

    @PUT
    @Path("/fundo")
    @Consumes(MediaType.APPLICATION_JSON)
    @RunOnVirtualThread
    @Operation(summary = "[Master] Escolhe o plano de fundo da página (uma cor pronta ou a foto já enviada)")
    public SalaoResponse escolherFundo(@Valid FundoRequest request) {
        return aparencia.escolherFundo(usuario.sub(), request.fundo());
    }

    @PUT
    @Path("/fundo/foto")
    @Consumes({FotoStorage.JPEG, FotoStorage.PNG, FotoStorage.WEBP})
    @RunOnVirtualThread
    @Operation(summary = "[Master] Envia uma foto e passa a usá-la como plano de fundo")
    public SalaoResponse definirFotoFundo(byte[] imagem) {
        return aparencia.definirFotoFundo(usuario.sub(), imagem);
    }

    @DELETE
    @Path("/fundo/foto")
    @RunOnVirtualThread
    @Operation(summary = "[Master] Remove a foto de fundo e volta ao padrão")
    public SalaoResponse removerFotoFundo() {
        return aparencia.removerFotoFundo(usuario.sub());
    }
}
