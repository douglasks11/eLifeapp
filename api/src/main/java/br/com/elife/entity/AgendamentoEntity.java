package br.com.elife.entity;

import io.quarkus.runtime.annotations.RegisterForReflection;
import lombok.*;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

@Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
@RegisterForReflection
public class AgendamentoEntity {
    public static final Set<String> ATIVOS = Set.of("AGENDADO", "CONFIRMADO");
    public static final Set<String> STATUS = Set.of("AGENDADO", "CONFIRMADO", "CONCLUIDO", "CANCELADO", "FALTOU");

    private UUID id;
    private UUID salaoId;
    private UUID membroId;
    private UUID clienteId;
    private UUID servicoId;
    private String servicoNome;
    private Integer duracaoMin;
    private Integer precoCentavos;
    private LocalDateTime inicio;
    private LocalDateTime fim;
    private LocalDateTime fimOcupado;
    private String status;
    private String origem;
    private Boolean encaixe;
    private String observacoes;
    private String tokenCliente;
    private String criadoPorSub;
    private UUID cupomId;
    private Integer descontoCentavos;

    // Preenchidos pelas consultas com JOIN (somente leitura).
    private String membroNome;
    private String clienteNome;
    private String clienteTelefone;
    private String cupomCodigo;

    public boolean isAtivo() {
        return ATIVOS.contains(status);
    }
}
