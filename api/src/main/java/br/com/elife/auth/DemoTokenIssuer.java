package br.com.elife.auth;

import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.Duration;

/** Emite o JWT local da conta demo, com as mesmas claims do Casdoor. */
@ApplicationScoped
public class DemoTokenIssuer {

    public static final String ISSUER = "elife-demo";

    public String emitir(String sub, String nome, String email) {
        return Jwt.issuer(ISSUER)
                .subject(sub)
                .upn(email)
                .claim("email", email)
                .claim("name", nome)
                .expiresIn(Duration.ofHours(12))
                .sign();
    }
}
