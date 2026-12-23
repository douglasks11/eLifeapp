package br.com.elife.entity;

import io.quarkus.runtime.annotations.RegisterForReflection;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
@RegisterForReflection
public class MembroEntity {
    public static final String MASTER = "MASTER";
    public static final String PROFISSIONAL = "PROFISSIONAL";

    private UUID id;
    private UUID salaoId;
    private String usuarioSub;
    private String nome;
    private String email;
    private String papel;
    private Boolean atende;
    private OffsetDateTime criadoEm;
    private String fotoKey;
    private String bio;

    public boolean isMaster() {
        return MASTER.equals(papel);
    }
}
