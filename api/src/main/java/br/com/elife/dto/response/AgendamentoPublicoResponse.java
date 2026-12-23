package br.com.elife.dto.response;

import java.time.LocalDateTime;

/** Visão do cliente sobre o próprio agendamento (acessada pelo token do link). */
public record AgendamentoPublicoResponse(String token, String salaoNome, String salaoSlug, String salaoTelefone,
                                         String servicoNome, String profissionalNome, int precoCentavos,
                                         LocalDateTime inicio, LocalDateTime fim, String status,
                                         boolean podeCancelar, LocalDateTime cancelavelAte,
                                         java.util.UUID servicoId, java.util.UUID membroId,
                                         int descontoCentavos, String cupomCodigo,
                                         /** Cartão fidelidade do cliente (null se o salão não tem programa ativo). */
                                         FidelidadeClienteResponse cartao) {
}
