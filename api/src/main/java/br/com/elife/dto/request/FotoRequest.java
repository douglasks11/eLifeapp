package br.com.elife.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Confirma a foto já enviada ao S3 (a chave devolvida pela URL de envio). */
public record FotoRequest(@NotBlank @Size(max = 300) String key) {
}
