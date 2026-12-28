package br.com.elife.limite;

import br.com.elife.dto.response.ErroResponse;
import io.netty.util.NetUtil;
import io.vertx.core.http.HttpServerRequest;
import jakarta.inject.Inject;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Arrays;
import java.util.HexFormat;
import java.util.concurrent.ConcurrentHashMap;

/** Barra rajadas nas rotas sem login com 429. A contagem fica na memória: vale para uma instância da API. */
@Slf4j
@Provider
@Limite(max = 0, minutos = 0)
public class LimiteFilter implements ContainerRequestFilter {

    private static final int LIMPAR_ACIMA_DE = 10_000;

    private record Janela(long fim, int chamadas) {
    }

    private final ConcurrentHashMap<String, Janela> janelas = new ConcurrentHashMap<>();

    @Context
    ResourceInfo recurso;
    @Inject
    HttpServerRequest http;
    @ConfigProperty(name = "elife.limite.ativo")
    boolean ativo;
    /** Cabeçalho em que a Cloudflare informa o visitante; ela sobrescreve o que vier de fora. */
    @ConfigProperty(name = "elife.limite.cabecalho-ip")
    String cabecalhoIp;

    @Override
    public void filter(ContainerRequestContext ctx) {
        if (!ativo) return;
        Limite doMetodo = recurso.getResourceMethod().getAnnotation(Limite.class);
        Limite l = doMetodo != null ? doMetodo : recurso.getResourceClass().getAnnotation(Limite.class);
        String grupo = recurso.getResourceClass().getSimpleName() + (doMetodo != null ? "." + recurso.getResourceMethod().getName() : "");

        long agora = System.currentTimeMillis();
        if (janelas.size() > LIMPAR_ACIMA_DE) janelas.values().removeIf(j -> j.fim() <= agora);
        Janela j = janelas.compute(grupo + "|" + visitante(), (k, v) ->
                v == null || v.fim() <= agora ? new Janela(agora + l.minutos() * 60_000L, 1) : new Janela(v.fim(), v.chamadas() + 1));
        if (j.chamadas() <= l.max()) return;
        if (j.chamadas() == l.max() + 1) log.warn("[LIMITE] Visitante barrado em {}", grupo);
        ctx.abortWith(Response.status(429).type(MediaType.APPLICATION_JSON)
                .header("Retry-After", Math.max(1, (j.fim() - agora + 999) / 1000))
                .entity(new ErroResponse("muitas_tentativas", "Muitas tentativas seguidas. Espere alguns minutos e tente de novo."))
                .build());
    }

    private String visitante() {
        byte[] ip = bytes(http.getHeader(cabecalhoIp));
        if (ip == null) ip = bytes(http.remoteAddress() == null ? null : http.remoteAddress().hostAddress());
        if (ip == null) return "?";
        // No IPv6 cada casa recebe uma faixa /64 inteira: conta a faixa, não o endereço.
        return HexFormat.of().formatHex(ip.length == 16 ? Arrays.copyOf(ip, 8) : ip);
    }

    private static byte[] bytes(String ip) {
        return ip == null ? null : NetUtil.createByteArrayFromIpAddressString(ip.trim());
    }
}
