package br.com.elife.entity;

import io.quarkus.runtime.annotations.RegisterForReflection;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
@RegisterForReflection
public class ClienteNotaEntity {
    private UUID id;
    private UUID salaoId;
    private UUID clienteId;
    private String autorSub;
    private String autorNome;
    private String texto;
    private OffsetDateTime criadoEm;
}
