package br.com.elife.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NotaRequest(@NotBlank(message = "Escreva a anotação") @Size(max = 1000) String texto) {
}
