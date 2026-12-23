package br.com.elife.dto.request;

import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

/** Cupom criado pelo master. Campos opcionais vazios = sem aquela restrição. */
public record CupomRequest(
        @NotBlank(message = "Informe o código")
        @Pattern(regexp = "^[A-Za-z0-9-]{3,20}$", message = "Código: de 3 a 20 letras, números ou hífen") String codigo,
        @Size(max = 120) String descricao,
        @NotNull @Pattern(regexp = "PERCENTUAL|VALOR", message = "Tipo inválido") String tipo,
        @NotNull(message = "Informe o valor do desconto") @Min(value = 1, message = "O desconto precisa ser maior que zero") Integer valor,
        LocalDate validoDe,
        LocalDate validoAte,
        @Min(value = 1, message = "Limite de usos precisa ser ao menos 1") Integer limiteUsos,
        @Min(value = 1, message = "Limite por cliente precisa ser ao menos 1") Integer limitePorCliente,
        @Min(0) Integer minimoCentavos,
        @Size(max = 9) List<@Pattern(regexp = "CORTE|BARBA|COLORACAO|QUIMICA|TRATAMENTO|PENTEADO|UNHAS|ESTETICA|OUTRO") String> categorias,
        @Size(max = 7) List<@Min(1) @Max(7) Integer> diasSemana,
        Boolean soPrimeiraVisita,
        @Pattern(regexp = "VINHO|CORAL|DOURADO|VERDE|AZUL|PRETO", message = "Cor inválida") String cor,
        Boolean ativo) {
}
