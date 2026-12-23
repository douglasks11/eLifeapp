package br.com.elife.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** Horários no fuso do salão, formato "2026-12-24T09:00". */
public record BloqueioRequest(
        @Pattern(regexp = "FOLGA|FERIAS|CURSO|OUTRO", message = "Tipo inválido") String tipo,
        @NotNull(message = "Informe o início") LocalDateTime inicio,
        @NotNull(message = "Informe o fim") LocalDateTime fim,
        @Size(max = 160) String motivo) {
}
