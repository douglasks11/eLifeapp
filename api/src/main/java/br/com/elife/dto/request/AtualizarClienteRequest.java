package br.com.elife.dto.request;

import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public record AtualizarClienteRequest(
        @NotBlank(message = "Informe o nome do cliente") @Size(max = 120) String nome,
        @Size(max = 20) String telefone,
        @Email(message = "E-mail inválido") @Size(max = 160) String email,
        @Size(max = 500) String observacoes,
        @Past(message = "Data de nascimento precisa estar no passado") LocalDate dataNascimento,
        @Size(max = 10, message = "Use no máximo 10 etiquetas") List<@Size(max = 30, message = "Etiqueta com no máximo 30 letras") String> etiquetas,
        @Pattern(regexp = "INSTAGRAM|INDICACAO|GOOGLE|WHATSAPP|PASSANTE|OUTRO", message = "Origem inválida") String comoConheceu,
        Boolean aceitaMensagens,
        @Size(max = 500) String cuidados,
        /** Cliente autorizou guardar alergias e restrições (dado sensível de saúde). */
        Boolean consentimentoCuidados) {
}
