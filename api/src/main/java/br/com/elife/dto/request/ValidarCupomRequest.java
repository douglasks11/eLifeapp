package br.com.elife.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

/** Pré-visualiza o desconto. No painel vem clienteId; no link público, o telefone (para achar o cliente). */
public record ValidarCupomRequest(
        @NotBlank(message = "Informe o cupom") @Size(max = 20) String codigo,
        @NotNull UUID servicoId,
        @NotNull LocalDateTime inicio,
        UUID clienteId,
        @Size(max = 20) String telefone) {
}
