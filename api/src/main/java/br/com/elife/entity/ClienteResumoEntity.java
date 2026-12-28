package br.com.elife.entity;

import io.quarkus.runtime.annotations.RegisterForReflection;
import lombok.*;

import java.time.LocalDateTime;

/** Cliente com os números do relacionamento, calculados a partir dos agendamentos. */
@Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
@RegisterForReflection
public class ClienteResumoEntity {
    private ClienteEntity cliente;
    private int visitas;
    private long gastoCentavos;
    private LocalDateTime primeiraVisita;
    private LocalDateTime ultimaVisita;
    private LocalDateTime proximo;
    private int faltas;
    private String profissionalPreferido;
    /** Foto da conta ligada à ficha (null = sem conta ou sem foto). */
    private String fotoKey;
}
