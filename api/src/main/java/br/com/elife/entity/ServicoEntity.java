package br.com.elife.entity;

import io.quarkus.runtime.annotations.RegisterForReflection;
import lombok.*;

import java.util.UUID;

@Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
@RegisterForReflection
public class ServicoEntity {
    private UUID id;
    private UUID salaoId;
    private UUID membroId;
    private String nome;
    private String categoria;
    private String descricao;
    private Integer duracaoMin;
    private Integer intervaloMin;
    private Integer precoCentavos;
    private Boolean ativo;
    private Integer retornoDias;
}
