package br.com.elife.entity;

import io.quarkus.runtime.annotations.RegisterForReflection;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
@RegisterForReflection
public class ConviteEntity {
    public static final String PENDENTE = "PENDENTE";
    public static final String ACEITO = "ACEITO";
    public static final String CANCELADO = "CANCELADO";

    private UUID id;
    private UUID salaoId;
    private String nome;
    private String email;
    private String token;
    private String status;
    private String criadoPorSub;
    private OffsetDateTime criadoEm;
    private OffsetDateTime expiraEm;
    private String aceitoPorSub;
    private OffsetDateTime aceitoEm;

    public boolean isUtilizavel() {
        return PENDENTE.equals(status) && expiraEm.isAfter(OffsetDateTime.now());
    }
}
