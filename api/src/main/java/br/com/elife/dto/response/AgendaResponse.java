package br.com.elife.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** Tudo que a tela de agenda precisa para desenhar um período: colunas, jornadas, bloqueios e agendamentos. */
public record AgendaResponse(LocalDate de, LocalDate ate, List<MembroResponse> membros, List<FaixaMembro> jornadas,
                             List<BloqueioResponse> bloqueios, List<AgendamentoResponse> agendamentos) {

    public record FaixaMembro(UUID membroId, int diaSemana,
                              @JsonFormat(pattern = "HH:mm") LocalTime inicio,
                              @JsonFormat(pattern = "HH:mm") LocalTime fim) {
    }
}
