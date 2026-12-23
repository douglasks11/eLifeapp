package br.com.elife.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RegrasRequest(
        @NotNull @Min(0) @Max(value = 168, message = "Antecedência mínima de até 168 horas (7 dias)") Integer antecedenciaMinHoras,
        @NotNull @Min(1) @Max(value = 365, message = "Antecedência máxima de até 365 dias") Integer antecedenciaMaxDias) {
}
