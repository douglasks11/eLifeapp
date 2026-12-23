package br.com.elife;

import io.smallrye.jwt.build.Jwt;

import java.time.Duration;

/** Tokens no formato do Casdoor (JWT-Standard), assinados com a chave de teste. */
final class TokensCasdoor {

    static final String EMISSOR = "http://casdoor-teste";

    private TokensCasdoor() {
    }

    static String acesso(String sub, String nome, String email) {
        return token(EMISSOR, "elifee-dev", "access-token", sub, nome, email, Duration.ofHours(1));
    }

    static String token(String iss, String aud, String tipo, String sub, String nome, String email, Duration validade) {
        return Jwt.issuer(iss).audience(aud).subject(sub)
                .claim("preferred_username", sub).claim("name", nome).claim("email", email)
                .claim("tokenType", tipo)
                .expiresAt(java.time.Instant.now().plus(validade))
                .sign();
    }
}
