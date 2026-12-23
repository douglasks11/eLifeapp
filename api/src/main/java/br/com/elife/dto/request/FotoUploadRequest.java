package br.com.elife.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

/** Pede a URL de envio de uma foto. alvo = MEMBRO (profissional) ou CLIENTE. */
public record FotoUploadRequest(
        @NotNull @Pattern(regexp = "MEMBRO|CLIENTE", message = "Alvo inválido") String alvo,
        @NotNull UUID id,
        @NotBlank String contentType,
        @NotNull @Positive Long tamanhoBytes) {
}
