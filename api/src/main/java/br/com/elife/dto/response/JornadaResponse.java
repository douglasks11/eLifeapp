package br.com.elife.dto.response;

import br.com.elife.dto.request.JornadaRequest.Faixa;

import java.util.List;
import java.util.UUID;

public record JornadaResponse(UUID membroId, List<Faixa> faixas) {
}
