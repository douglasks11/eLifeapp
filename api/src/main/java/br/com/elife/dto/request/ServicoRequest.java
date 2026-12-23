package br.com.elife.dto.request;

import jakarta.validation.constraints.*;

public record ServicoRequest(
        @NotBlank(message = "Informe o nome do serviço") @Size(max = 80) String nome,
        @Pattern(regexp = "CORTE|BARBA|COLORACAO|QUIMICA|TRATAMENTO|PENTEADO|UNHAS|ESTETICA|OUTRO", message = "Categoria inválida") String categoria,
        @Size(max = 255) String descricao,
        @NotNull(message = "Informe a duração") @Min(value = 5, message = "Duração mínima de 5 minutos") @Max(value = 600, message = "Duração máxima de 10 horas") Integer duracaoMin,
        @Min(0) @Max(value = 120, message = "Intervalo máximo de 120 minutos") Integer intervaloMin,
        @NotNull(message = "Informe o preço") @Min(value = 0, message = "Preço não pode ser negativo") Integer precoCentavos,
        Boolean ativo,
        @Min(value = 1, message = "Retorno mínimo de 1 dia") @Max(value = 365, message = "Retorno máximo de 365 dias") Integer retornoDias) {
}
