package br.com.elife.entity;

import io.quarkus.runtime.annotations.RegisterForReflection;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
@RegisterForReflection
public class ClienteEntity {
    private UUID id;
    private UUID salaoId;
    private String nome;
    private String telefone;
    private String email;
    private String usuarioSub;
    private String observacoes;
    private java.time.LocalDate dataNascimento;
    private java.util.List<String> etiquetas;
    private String comoConheceu;
    private Boolean aceitaMensagens;
    private String cuidados;
    private OffsetDateTime cuidadosConsentidoEm;
    private String fotoKey;
    private OffsetDateTime criadoEm;
}
