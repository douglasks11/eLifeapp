package br.com.elife.dto.response;

import java.time.OffsetDateTime;
import java.util.UUID;

/** link: no modo demo é mostrado na tela; com e-mail configurado (Fase 5) vai por e-mail. */
public record ConviteResponse(UUID id, String nome, String email, String status, OffsetDateTime expiraEm, String link) {
}
