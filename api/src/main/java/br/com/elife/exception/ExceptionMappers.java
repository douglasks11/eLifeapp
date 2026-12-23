package br.com.elife.exception;

import br.com.elife.dto.response.ErroResponse;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/** Padroniza os erros da API como {"erro": "...", "mensagem": "..."}. */
@Slf4j
public class ExceptionMappers {

    @ServerExceptionMapper
    public Response regra(RegraNegocioException e) {
        return Response.status(422).entity(new ErroResponse(e.getCodigo(), e.getMessage())).build();
    }

    @ServerExceptionMapper
    public Response naoEncontrado(NaoEncontradoException e) {
        return Response.status(404).entity(new ErroResponse("nao_encontrado", e.getMessage())).build();
    }

    @ServerExceptionMapper
    public Response proibido(ProibidoException e) {
        return Response.status(403).entity(new ErroResponse("proibido", e.getMessage())).build();
    }
}
