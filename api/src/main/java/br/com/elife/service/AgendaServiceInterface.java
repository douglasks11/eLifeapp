package br.com.elife.service;

import br.com.elife.dto.request.AgendamentoRequest;
import br.com.elife.dto.request.ClienteRequest;
import br.com.elife.dto.request.RemarcarRequest;
import br.com.elife.dto.response.AgendaResponse;
import br.com.elife.dto.response.AgendamentoResponse;
import br.com.elife.dto.response.ClienteResponse;
import br.com.elife.dto.response.DisponibilidadeResponse;

import java.time.LocalDate;
import java.util.UUID;

public interface AgendaServiceInterface {
    AgendaResponse agenda(String sub, LocalDate de, int dias);

    DisponibilidadeResponse disponibilidade(String sub, UUID membroId, UUID servicoId, LocalDate data);

    AgendamentoResponse criar(String sub, AgendamentoRequest request);

    AgendamentoResponse remarcar(String sub, UUID id, RemarcarRequest request);

    AgendamentoResponse mudarStatus(String sub, UUID id, String status);

    ClienteResponse cadastrarCliente(String sub, ClienteRequest request);
}
