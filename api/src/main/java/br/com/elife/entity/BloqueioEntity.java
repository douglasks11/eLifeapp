package br.com.elife.entity;

import io.quarkus.runtime.annotations.RegisterForReflection;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
@RegisterForReflection
public class BloqueioEntity {
    private UUID id;
    private UUID membroId;
    private String tipo;
    /** Horário local do salão. */
    private LocalDateTime inicio;
    private LocalDateTime fim;
    private String motivo;
    private String criadoPorSub;
}
