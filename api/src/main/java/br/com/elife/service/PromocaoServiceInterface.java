package br.com.elife.service;

import br.com.elife.dto.request.CupomRequest;
import br.com.elife.dto.request.FidelidadeRequest;
import br.com.elife.dto.request.ValidarCupomRequest;
import br.com.elife.dto.response.*;
import br.com.elife.entity.SalaoEntity;
import br.com.elife.entity.ServicoEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface PromocaoServiceInterface {

    /** Resultado de aplicar um cupom a um serviço/horário. */
    record Aplicacao(UUID cupomId, String codigo, String descricao, int precoOriginal, int desconto, int precoFinal) {
        public CupomAplicadoResponse resposta() {
            return new CupomAplicadoResponse(codigo, descricao, precoOriginal, desconto, precoFinal);
        }
    }

    List<CupomResponse> cupons(String sub);

    CupomResponse criar(String sub, CupomRequest r);

    CupomResponse atualizar(String sub, UUID id, CupomRequest r);

    void apagar(String sub, UUID id);

    CupomAplicadoResponse validarNoPainel(String sub, ValidarCupomRequest r);

    /** Confere todas as regras e calcula o desconto. clienteId pode ser null (cliente novo). */
    Aplicacao aplicar(SalaoEntity s, String codigo, ServicoEntity sv, LocalDateTime inicio, UUID dono, java.util.Collection<UUID> fichas);

    FidelidadeResponse fidelidade(String sub);

    FidelidadeResponse salvarFidelidade(String sub, FidelidadeRequest r);

    FidelidadeClienteResponse fidelidadeDoCliente(String sub, UUID clienteId);

    /** Cartão do cliente sem checar acesso (uso interno: página do agendamento). null se o programa está desligado. */
    FidelidadeClienteResponse cartao(UUID salaoId, UUID clienteId);

    /** Depois de um atendimento concluído: emite o prêmio se o cliente completou o cartão. */
    void verificarPremio(UUID salaoId, UUID clienteId);

    /** Confere todos os clientes do salão (ao salvar o programa e no seed do demo). */
    void verificarTodos(UUID salaoId);
}
