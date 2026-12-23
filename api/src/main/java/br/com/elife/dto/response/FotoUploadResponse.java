package br.com.elife.dto.response;

import java.time.Instant;

/** O navegador faz PUT do arquivo em uploadUrl com o header Content-Type igual a contentType. */
public record FotoUploadResponse(String key, String uploadUrl, String contentType, Instant expiraEm) {
}
