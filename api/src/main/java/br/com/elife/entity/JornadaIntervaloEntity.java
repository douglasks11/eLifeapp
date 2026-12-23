package br.com.elife.entity;

import io.quarkus.runtime.annotations.RegisterForReflection;
import lombok.*;

import java.time.LocalTime;
import java.util.UUID;

@Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
@RegisterForReflection
public class JornadaIntervaloEntity {
    private UUID id;
    private UUID membroId;
    /** 1 = segunda ... 7 = domingo (ISO). */
    private Integer diaSemana;
    private LocalTime inicio;
    private LocalTime fim;
}
