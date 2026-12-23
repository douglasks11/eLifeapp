package br.com.elife.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.UUID;

/** membroId opcional: troca de profissional (arrastar para outra coluna). */
public record RemarcarRequest(@NotNull LocalDateTime inicio, UUID membroId, Boolean encaixe) {
}
