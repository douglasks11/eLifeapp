package br.com.elife.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClienteRequest(
        @NotBlank(message = "Informe o nome do cliente") @Size(max = 120) String nome,
        @Size(max = 20) String telefone,
        @Email(message = "E-mail inválido") @Size(max = 160) String email,
        @Size(max = 500) String observacoes) {
}
