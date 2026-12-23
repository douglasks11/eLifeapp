package br.com.elife.service;

import br.com.elife.dto.request.BloqueioRequest;
import br.com.elife.dto.request.JornadaRequest;
import br.com.elife.dto.response.BloqueioResponse;
import br.com.elife.dto.response.JornadaResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface JornadaServiceInterface {
    JornadaResponse jornada(String sub, UUID membroId);

    JornadaResponse salvarJornada(String sub, UUID membroId, JornadaRequest request);

    List<BloqueioResponse> bloqueios(String sub, UUID membroId, LocalDate de, LocalDate ate);

    BloqueioResponse criarBloqueio(String sub, UUID membroId, BloqueioRequest request);

    void apagarBloqueio(String sub, UUID bloqueioId);
}
