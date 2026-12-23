package br.com.elife.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record StatusRequest(
        @NotNull @Pattern(regexp = "AGENDADO|CONFIRMADO|CONCLUIDO|CANCELADO|FALTOU", message = "Status inválido") String status) {
}
