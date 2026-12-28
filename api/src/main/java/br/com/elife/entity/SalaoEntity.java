package br.com.elife.entity;

import io.quarkus.runtime.annotations.RegisterForReflection;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
@RegisterForReflection
public class SalaoEntity {
    public static final String FUNDO_PADRAO = "PADRAO";
    public static final String FUNDO_FOTO = "FOTO";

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
    private String capaKey;
    /** Cor pronta do plano de fundo da página pública, ou FOTO (usa fundoKey). */
    private String fundo;
    private String fundoKey;
    private OffsetDateTime criadoEm;
    private OffsetDateTime atualizadoEm;
}
