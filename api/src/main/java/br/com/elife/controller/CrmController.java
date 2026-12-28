package br.com.elife.controller;

import br.com.elife.auth.UsuarioAtual;
import br.com.elife.dto.request.AtualizarClienteRequest;
import br.com.elife.dto.request.NotaRequest;
import br.com.elife.dto.response.ClienteResumoResponse;
import br.com.elife.dto.response.FichaClienteResponse;
import br.com.elife.dto.response.SegmentoResponse;
import br.com.elife.dto.response.FidelidadeClienteResponse;
import br.com.elife.service.CrmServiceInterface;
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

/** CRM: clientes com números de relacionamento, ficha, anotações e segmentos. */
@Path("/v1/salao/crm")
@Produces(MediaType.APPLICATION_JSON)
@Authenticated
public class CrmController {

    @Inject
    UsuarioAtual usuario;
    @Inject
    CrmServiceInterface crm;
    @Inject
    PromocaoServiceInterface promocoes;

    @GET
    @Path("/clientes/{id}/fidelidade")
    @RunOnVirtualThread
    @Operation(summary = "Cartão fidelidade do cliente: carimbos e prêmios")
    public FidelidadeClienteResponse fidelidade(@PathParam("id") UUID id) {
        return promocoes.fidelidadeDoCliente(usuario.sub(), id);
    }

    @GET
    @Path("/clientes")
    @RunOnVirtualThread
    @Operation(summary = "Clientes com visitas, gasto, frequência, última visita e próximo horário")
    public List<ClienteResumoResponse> clientes() {
        return crm.clientes(usuario.sub());
    }

    @GET
    @Path("/segmentos")
    @RunOnVirtualThread
    @Operation(summary = "Listas prontas para chamar: retorno, sumidos, aniversariantes, VIP e faltosos")
    public List<SegmentoResponse> segmentos() {
        return crm.segmentos(usuario.sub());
    }

    @GET
    @Path("/clientes/{id}")
    @RunOnVirtualThread
    @Operation(summary = "Ficha do cliente: números, dados, histórico e anotações")
    public FichaClienteResponse ficha(@PathParam("id") UUID id) {
        return crm.ficha(usuario.sub(), id);
    }

    @PUT
    @Path("/clientes/{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @RunOnVirtualThread
    @Operation(summary = "Atualiza dados, etiquetas, aniversário, origem, autorização de mensagens e cuidados")
    public FichaClienteResponse atualizar(@PathParam("id") UUID id, @Valid AtualizarClienteRequest request) {
        return crm.atualizar(usuario.sub(), id, request);
    }

    @POST
    @Path("/clientes/{id}/notas")
    @Consumes(MediaType.APPLICATION_JSON)
    @RunOnVirtualThread
    @Operation(summary = "Nova anotação de atendimento (fórmula, preferência...)")
    public FichaClienteResponse novaNota(@PathParam("id") UUID id, @Valid NotaRequest request) {
        return crm.novaNota(usuario.sub(), usuario.nome(), id, request);
    }

    @DELETE
    @Path("/notas/{id}")
    @RunOnVirtualThread
    @Operation(summary = "Apaga uma anotação (autor ou master)")
    public Response apagarNota(@PathParam("id") UUID id) {
        crm.apagarNota(usuario.sub(), id);
        return Response.noContent().build();
    }

    @Inject
    br.com.elife.service.PerfilServiceInterface perfil;

    @PUT
    @Path("/clientes/{id}/foto")
    @Consumes({br.com.elife.storage.FotoStorage.JPEG, br.com.elife.storage.FotoStorage.PNG, br.com.elife.storage.FotoStorage.WEBP})
    @RunOnVirtualThread
    @Operation(summary = "Envia a foto do cliente")
    public br.com.elife.dto.response.FotoResponse definirFoto(@PathParam("id") UUID id, byte[] imagem) {
        return perfil.definirFotoCliente(usuario.sub(), id, imagem);
    }

    @DELETE
    @Path("/clientes/{id}/foto")
    @RunOnVirtualThread
    @Operation(summary = "Remove a foto do cliente")
    public Response removerFoto(@PathParam("id") UUID id) {
        perfil.removerFotoCliente(usuario.sub(), id);
        return Response.noContent().build();
    }
}
