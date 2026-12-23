package br.com.elife.auth;

import br.com.elife.exception.ProibidoException;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.jwt.JsonWebToken;

/**
 * Quem está chamando a API, lido do JWT.
 * O token vem do Casdoor ou, em dev, do login demo, com as mesmas claims
 * (sub, email, name). O resto do código só depende desta classe.
 */
@RequestScoped
public class UsuarioAtual {

    @Inject
    JsonWebToken jwt;

    public String sub() {
        String sub = jwt.getSubject();
        if (sub == null || sub.isBlank()) {
            throw new ProibidoException("Sessão inválida: faça login novamente.");
        }
        return sub;
    }

    public String email() {
        String email = jwt.getClaim("email");
        return email != null ? email : jwt.getClaim("upn");
    }

    public String nome() {
        String nome = jwt.getClaim("name");
        if (nome == null) nome = jwt.getClaim("preferred_username");
        return nome != null ? nome : email();
    }
}
