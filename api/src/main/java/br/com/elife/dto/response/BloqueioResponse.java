package br.com.elife.dto.response;

import br.com.elife.entity.BloqueioEntity;

import java.time.LocalDateTime;
import java.util.UUID;

public record BloqueioResponse(UUID id, UUID membroId, String tipo, LocalDateTime inicio, LocalDateTime fim, String motivo) {
    public static BloqueioResponse de(BloqueioEntity b) {
        return new BloqueioResponse(b.getId(), b.getMembroId(), b.getTipo(), b.getInicio(), b.getFim(), b.getMotivo());
    }
}
