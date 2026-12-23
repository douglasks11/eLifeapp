package br.com.elife.repository;

import br.com.elife.entity.CupomEntity;
import br.com.elife.entity.FidelidadeEntity;

import java.util.List;
import java.util.UUID;

public interface PromocaoRepositoryInterface {

    /** Contagem de fidelidade de um cliente: visitas que contam e prêmios já recebidos. */
    record Contagem(UUID clienteId, String nome, String telefone, int elegiveis, int premios) {
    }

    record Totais(int emitidos, int usados) {
    }

    List<CupomEntity> listar(UUID salaoId);

    CupomEntity buscar(UUID id, UUID salaoId);

    CupomEntity buscarPorCodigo(UUID salaoId, String codigo);

    List<CupomEntity> doCliente(UUID clienteId);

    UUID inserir(CupomEntity c);

    boolean atualizar(CupomEntity c);

    boolean apagar(UUID id, UUID salaoId);

    int usosDoCliente(UUID cupomId, UUID clienteId);

    boolean clienteJaVeio(UUID clienteId);

    FidelidadeEntity fidelidade(UUID salaoId);

    void salvarFidelidade(FidelidadeEntity f);

    List<Contagem> contagens(FidelidadeEntity f);

    void registrarPremio(UUID salaoId, UUID clienteId, UUID cupomId);

    Totais totais(UUID salaoId);
}
