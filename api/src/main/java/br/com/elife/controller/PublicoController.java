package br.com.elife.controller;

import br.com.elife.dto.request.AgendamentoPublicoRequest;
import br.com.elife.dto.request.ValidarCupomRequest;
import br.com.elife.dto.response.CupomAplicadoResponse;
import br.com.elife.dto.response.AgendamentoPublicoResponse;
import br.com.elife.dto.response.DiaDisponivelResponse;
import br.com.elife.dto.response.DisponibilidadeResponse;
import br.com.elife.dto.response.SalaoPublicoResponse;
import br.com.elife.limite.Limite;
import br.com.elife.exception.RegraNegocioException;
import br.com.elife.service.PublicoServiceInterface;
import io.quarkus.security.identity.SecurityIdentity;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.eclipse.microprofile.openapi.annotations.Operation;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Endpoints sem login usados pela página pública do salão e pelo link do agendamento. */
@Path("/v1/publico")
@Produces(MediaType.APPLICATION_JSON)
@PermitAll
@Limite(max = 180, minutos = 1)
public class PublicoController {

    @Inject
    PublicoServiceInterface service;
    @Inject
    SecurityIdentity identidade;
    @Inject
    JsonWebToken jwt;

    @GET
    @Path("/saloes/{slug}")
    @RunOnVirtualThread
    @Operation(summary = "Página pública do salão: profissionais e serviços ativos")
    public SalaoPublicoResponse salao(@PathParam("slug") String slug) {
        return service.salao(slug);
    }

    @GET
    @Path("/saloes/{slug}/dias")
    @RunOnVirtualThread
    @Operation(summary = "Próximos dias e quantos horários livres cada um tem para o serviço")
    public List<DiaDisponivelResponse> dias(@PathParam("slug") String slug, @QueryParam("servicoId") UUID servicoId,
                                            @QueryParam("de") LocalDate de, @QueryParam("dias") @DefaultValue("14") int dias) {
        return service.dias(slug, servicoId, de, dias);
    }

    @GET
    @Path("/saloes/{slug}/horarios")
    @RunOnVirtualThread
    @Operation(summary = "Horários livres do serviço no dia (com antecedência mínima e máxima do salão)")
    public DisponibilidadeResponse horarios(@PathParam("slug") String slug, @QueryParam("servicoId") UUID servicoId,
                                            @QueryParam("data") LocalDate data) {
        if (data == null) throw new RegraNegocioException("parametros", "Informe a data.");
        return service.horarios(slug, servicoId, data);
    }

    @POST
    @Path("/saloes/{slug}/agendamentos")
    @Limite(max = 10, minutos = 10)
    @Consumes(MediaType.APPLICATION_JSON)
    @RunOnVirtualThread
    @Operation(summary = "Cliente agenda pelo link (login opcional)")
    public Response agendar(@PathParam("slug") String slug, @Valid AgendamentoPublicoRequest request) {
        String sub = identidade.isAnonymous() ? null : jwt.getSubject();
        String email = identidade.isAnonymous() ? null : jwt.getClaim("email");
        return Response.status(Response.Status.CREATED).entity(service.agendar(slug, request, sub, email)).build();
    }

    @POST
    @Path("/saloes/{slug}/cupom")
    @Limite(max = 60, minutos = 10)
    @Consumes(MediaType.APPLICATION_JSON)
    @RunOnVirtualThread
    @Operation(summary = "Confere um cupom e mostra o desconto antes de confirmar")
    public CupomAplicadoResponse cupom(@PathParam("slug") String slug, @Valid ValidarCupomRequest request) {
        return service.validarCupom(slug, request, identidade.isAnonymous() ? null : jwt.getSubject());
    }

    @GET
    @Path("/agendamentos/{token}")
    @RunOnVirtualThread
    @Operation(summary = "Cliente vê o próprio agendamento pelo link")
    public AgendamentoPublicoResponse ver(@PathParam("token") String token) {
        return service.verPorToken(token, identidade.isAnonymous() ? null : jwt.getSubject());
    }

    @POST
    @Path("/agendamentos/{token}/cancelar")
    @RunOnVirtualThread
    @Operation(summary = "Cliente cancela pelo link, respeitando a antecedência mínima do salão")
    public AgendamentoPublicoResponse cancelar(@PathParam("token") String token) {
        return service.cancelarPorToken(token);
    }
}
