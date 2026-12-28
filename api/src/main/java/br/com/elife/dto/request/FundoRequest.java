package br.com.elife.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record FundoRequest(
        @NotNull @Pattern(regexp = "PADRAO|ROSE|AREIA|MENTA|CEU|LAVANDA|GRAFITE|FOTO", message = "Plano de fundo inválido") String fundo) {
}
