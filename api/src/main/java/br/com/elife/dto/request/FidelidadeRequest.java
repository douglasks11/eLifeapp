package br.com.elife.dto.request;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record FidelidadeRequest(
        @NotNull Boolean ativo,
        @NotBlank(message = "Dê um nome ao programa") @Size(max = 60) String nome,
        @NotNull @Min(value = 2, message = "Ao menos 2 visitas") @Max(value = 50, message = "No máximo 50 visitas") Integer visitas,
        @NotNull @Pattern(regexp = "PERCENTUAL|VALOR") String tipo,
        @NotNull @Min(value = 1, message = "O prêmio precisa ser maior que zero") Integer valor,
        @NotNull @Min(value = 7, message = "Validade de ao menos 7 dias") @Max(value = 365, message = "Validade de no máximo 365 dias") Integer validadeDias,
        @Min(0) Integer minimoCentavos,
        @NotNull(message = "Informe desde quando as visitas contam") LocalDate contaDesde) {
}
