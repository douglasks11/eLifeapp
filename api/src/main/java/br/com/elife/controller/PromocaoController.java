package br.com.elife.controller;

import br.com.elife.auth.UsuarioAtual;
import br.com.elife.dto.request.CupomRequest;
import br.com.elife.dto.request.FidelidadeRequest;
import br.com.elife.dto.request.ValidarCupomRequest;
import br.com.elife.dto.response.CupomAplicadoResponse;
import br.com.elife.dto.response.CupomResponse;
import br.com.elife.dto.response.FidelidadeResponse;
import br.com.elife.service.PromocaoServiceInterface;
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

/** Cupons de desconto e programa de fidelidade do salão. */
@Path("/v1/salao")
@Produces(MediaType.APPLICATION_JSON)
@Authenticated
public class PromocaoController {

    @Inject
    UsuarioAtual usuario;
    @Inject
    PromocaoServiceInterface promocoes;

    @GET
    @Path("/cupons")
    @RunOnVirtualThread
    @Operation(summary = "Cupons do salão com usos e desconto concedido (master)")
    public List<CupomResponse> cupons() {
        return promocoes.cupons(usuario.sub());
    }

    @POST
    @Path("/cupons")
    @Consumes(MediaType.APPLICATION_JSON)
    @RunOnVirtualThread
    @Operation(summary = "Cria um cupom (master)")
    public Response criar(@Valid CupomRequest request) {
        return Response.status(Response.Status.CREATED).entity(promocoes.criar(usuario.sub(), request)).build();
    }

    @PUT
    @Path("/cupons/{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @RunOnVirtualThread
    @Operation(summary = "Edita, pausa ou reativa um cupom (master)")
    public CupomResponse atualizar(@PathParam("id") UUID id, @Valid CupomRequest request) {
        return promocoes.atualizar(usuario.sub(), id, request);
    }

    @DELETE
    @Path("/cupons/{id}")
    @RunOnVirtualThread
    @Operation(summary = "Apaga um cupom que nunca foi usado (master)")
    public Response apagar(@PathParam("id") UUID id) {
        promocoes.apagar(usuario.sub(), id);
        return Response.noContent().build();
    }

    @POST
    @Path("/cupons/validar")
    @Consumes(MediaType.APPLICATION_JSON)
    @RunOnVirtualThread
    @Operation(summary = "Calcula o desconto de um cupom para serviço, horário e cliente")
    public CupomAplicadoResponse validar(@Valid ValidarCupomRequest request) {
        return promocoes.validarNoPainel(usuario.sub(), request);
    }

    @GET
    @Path("/fidelidade")
    @RunOnVirtualThread
    @Operation(summary = "Programa de fidelidade: regras, prêmios emitidos/usados e clientes perto do prêmio (master)")
    public FidelidadeResponse fidelidade() {
        return promocoes.fidelidade(usuario.sub());
    }

    @PUT
    @Path("/fidelidade")
    @Consumes(MediaType.APPLICATION_JSON)
    @RunOnVirtualThread
    @Operation(summary = "Configura, liga ou desliga o programa de fidelidade (master)")
    public FidelidadeResponse salvarFidelidade(@Valid FidelidadeRequest request) {
        return promocoes.salvarFidelidade(usuario.sub(), request);
    }
}
