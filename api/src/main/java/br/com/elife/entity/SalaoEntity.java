package br.com.elife.entity;

import io.quarkus.runtime.annotations.RegisterForReflection;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
@RegisterForReflection
public class SalaoEntity {
    private UUID id;
    private String nome;
    private String slug;
    private String publico;
    private String telefone;
    private String endereco;
    private String cidade;
    private String uf;
    private Boolean demo;
    private String fuso;
    private Integer antecedenciaMinHoras;
    private Integer antecedenciaMaxDias;
    private OffsetDateTime criadoEm;
    private OffsetDateTime atualizadoEm;
}
