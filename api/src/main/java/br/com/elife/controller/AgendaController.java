package br.com.elife.controller;

import br.com.elife.auth.UsuarioAtual;
import br.com.elife.dto.response.AgendaResponse;
import br.com.elife.dto.response.DisponibilidadeResponse;
import br.com.elife.exception.RegraNegocioException;
import br.com.elife.service.AgendaServiceInterface;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;

import java.time.LocalDate;
import java.util.UUID;

@Path("/v1/salao/agenda")
@Produces(MediaType.APPLICATION_JSON)
@Authenticated
public class AgendaController {

    @Inject
    UsuarioAtual usuario;
    @Inject
    AgendaServiceInterface service;

    @GET
    @RunOnVirtualThread
    @Operation(summary = "Agenda de 1 a 31 dias a partir de 'de': colunas, jornadas, bloqueios e agendamentos")
    public AgendaResponse agenda(@QueryParam("de") LocalDate de, @QueryParam("dias") @DefaultValue("1") int dias) {
        return service.agenda(usuario.sub(), de != null ? de : LocalDate.now(), dias);
    }

    @GET
    @Path("/disponibilidade")
    @RunOnVirtualThread
    @Operation(summary = "Horários livres do profissional para o serviço no dia")
    public DisponibilidadeResponse disponibilidade(@QueryParam("membroId") UUID membroId,
                                                   @QueryParam("servicoId") UUID servicoId,
                                                   @QueryParam("data") LocalDate data) {
        if (membroId == null || servicoId == null || data == null) {
            throw new RegraNegocioException("parametros", "Informe membroId, servicoId e data.");
        }
        return service.disponibilidade(usuario.sub(), membroId, servicoId, data);
    }
}
