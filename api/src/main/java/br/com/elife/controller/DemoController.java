package br.com.elife.controller;

import br.com.elife.dto.request.DemoLoginRequest;
import br.com.elife.dto.response.DemoLoginResponse;
import br.com.elife.dto.response.DemoPersonaResponse;
import br.com.elife.service.DemoServiceInterface;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;

import java.util.List;
import java.util.Map;

@Path("/v1/demo")
@Produces(MediaType.APPLICATION_JSON)
@PermitAll
public class DemoController {

    @Inject
    DemoServiceInterface service;

    @GET
    @Path("/status")
    @RunOnVirtualThread
    @Operation(summary = "Diz se o modo demonstração está ligado")
    public Map<String, Boolean> status() {
        return Map.of("habilitado", service.habilitado());
    }

    @GET
    @Path("/personas")
    @RunOnVirtualThread
    @Operation(summary = "Lista os usuários fake disponíveis para o 'Entrar como'")
    public List<DemoPersonaResponse> personas() {
        return service.personas();
    }

    @POST
    @Path("/login")
    @Consumes(MediaType.APPLICATION_JSON)
    @RunOnVirtualThread
    @Operation(summary = "Login sem senha como uma persona demo; devolve um JWT local")
    public DemoLoginResponse login(@Valid DemoLoginRequest request) {
        return service.login(request);
    }

    @POST
    @Path("/reset")
    @RunOnVirtualThread
    @Operation(summary = "Apaga e recria os dados de demonstração")
    public Map<String, Boolean> reset() {
        service.resetar();
        return Map.of("ok", true);
    }
}
