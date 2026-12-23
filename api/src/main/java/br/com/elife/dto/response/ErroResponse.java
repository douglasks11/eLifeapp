package br.com.elife.dto.response;

import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
public record ErroResponse(String erro, String mensagem) {
}
