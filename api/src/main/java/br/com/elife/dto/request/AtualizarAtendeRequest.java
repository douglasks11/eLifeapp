package br.com.elife.dto.request;

import jakarta.validation.constraints.NotNull;

public record AtualizarAtendeRequest(@NotNull Boolean atende) {
}
