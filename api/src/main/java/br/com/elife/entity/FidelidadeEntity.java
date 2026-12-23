package br.com.elife.entity;

import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

/** Programa de fidelidade do salão: a cada N visitas concluídas, o cliente ganha um cupom pessoal. */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class FidelidadeEntity {
    private UUID salaoId;
    private Boolean ativo;
    private String nome;
    private Integer visitas;
    private String tipo;
    private Integer valor;
    private Integer validadeDias;
    private Integer minimoCentavos;
    private LocalDate contaDesde;
}
