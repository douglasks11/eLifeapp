package br.com.elife.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;
import java.util.List;

/** A semana inteira do profissional. Dia sem faixa = folga fixa. */
public record JornadaRequest(@NotNull @Valid List<Faixa> faixas) {

    /** diaSemana: 1 = segunda ... 7 = domingo. Horários "HH:mm". */
    public record Faixa(@NotNull @Min(1) @Max(7) Integer diaSemana, @NotNull @JsonFormat(pattern = "HH:mm") LocalTime inicio,
                        @NotNull @JsonFormat(pattern = "HH:mm") LocalTime fim) {
    }
}
