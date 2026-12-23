package br.com.elife.dto.response;

/** O que a pessoa convidada vê antes de aceitar. motivo preenchido quando valido = false. */
public record ConvitePublicoResponse(String salaoNome, String nome, String email, boolean valido, String motivo) {
}
