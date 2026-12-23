package br.com.elife.auth;

import io.quarkus.oidc.TenantResolver;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Base64;

/**
 * Escolhe quem valida o token: a chave local (conta demo) ou o Casdoor (todo o resto).
 * Só lê o "iss" para escolher; a assinatura e o emissor são conferidos depois, pelo tenant escolhido.
 */
@ApplicationScoped
public class TenantPorEmissor implements TenantResolver {

    /**
     * Sem resposta daqui, o Quarkus procura um tenant com o nome de algum trecho da URL. O "_" garante
     * que nenhuma rota (/v1/demo/...) nem slug de salão caia neste por engano.
     */
    private static final String TENANT_DEMO = "token_demo";

    @ConfigProperty(name = "elife.demo.enabled")
    boolean demoHabilitado;

    @Override
    public String resolve(RoutingContext contexto) {
        if (!demoHabilitado) return null;
        return DemoTokenIssuer.ISSUER.equals(emissor(contexto.request().getHeader("Authorization"))) ? TENANT_DEMO : null;
    }

    private static String emissor(String cabecalho) {
        if (cabecalho == null || !cabecalho.regionMatches(true, 0, "Bearer ", 0, 7)) return null;
        String[] partes = cabecalho.substring(7).trim().split("\\.");
        if (partes.length != 3) return null;
        try {
            return new JsonObject(new String(Base64.getUrlDecoder().decode(partes[1]))).getString("iss");
        } catch (RuntimeException e) {
            return null; // token malformado: o tenant padrão recusa
        }
    }
}
