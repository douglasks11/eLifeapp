package br.com.elife.controller;

import br.com.elife.auth.UsuarioAtual;
import br.com.elife.dto.request.CriarSalaoRequest;
import br.com.elife.dto.response.AgendamentoPublicoResponse;
import br.com.elife.dto.response.FotoResponse;
import br.com.elife.dto.response.MeResponse;
import br.com.elife.service.ContaServiceInterface;
import br.com.elife.service.PerfilServiceInterface;
import br.com.elife.service.PublicoServiceInterface;
import br.com.elife.storage.FotoStorage;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;

import java.util.List;

@Path("/v1")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Authenticated
public class ContaController {

    @Inject
    UsuarioAtual usuario;
    @Inject
    ContaServiceInterface contas;
    @Inject
    PublicoServiceInterface publico;
    @Inject
    PerfilServiceInterface perfil;

    @GET
    @Path("/me")
    @RunOnVirtualThread
    @Operation(summary = "Usuário logado, papel e salão (papel null = ainda sem salão)")
    public MeResponse me() {
        return contas.me(usuario.sub(), usuario.nome(), usuario.email());
    }

    @PUT
    @Path("/me/foto")
    @Consumes({FotoStorage.JPEG, FotoStorage.PNG, FotoStorage.WEBP})
    @RunOnVirtualThread
    @Operation(summary = "Envia a foto da conta, vista pelos salões onde a pessoa agenda")
    public FotoResponse definirFoto(byte[] imagem) {
        return perfil.definirFotoConta(usuario.sub(), usuario.nome(), usuario.email(), imagem);
    }

    @DELETE
    @Path("/me/foto")
    @RunOnVirtualThread
    @Operation(summary = "Remove a foto da conta")
    public Response removerFoto() {
        perfil.removerFotoConta(usuario.sub(), usuario.nome(), usuario.email());
        return Response.noContent().build();
    }

    @POST
    @Path("/saloes")
    @RunOnVirtualThread
    @Operation(summary = "Onboarding: cria o salão e torna o usuário MASTER")
    public MeResponse criarSalao(@Valid CriarSalaoRequest request) {
        return contas.criarSalao(usuario.sub(), usuario.nome(), usuario.email(), request);
    }

    @GET
    @Path("/meus-agendamentos")
    @RunOnVirtualThread
    @Operation(summary = "Agendamentos do cliente logado, em todos os salões")
    public List<AgendamentoPublicoResponse> meusAgendamentos() {
        return publico.doUsuario(usuario.sub());
    }
}
