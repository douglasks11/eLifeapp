package br.com.elife.repository;

import br.com.elife.entity.ServicoEntity;

import java.util.List;
import java.util.UUID;

public interface ServicoRepositoryInterface {
    List<ServicoEntity> listarDoMembro(UUID membroId);

    List<ServicoEntity> listarDoSalao(UUID salaoId);

    ServicoEntity buscar(UUID id, UUID salaoId);

    ServicoEntity inserir(ServicoEntity servico);

    ServicoEntity atualizar(ServicoEntity servico);

    boolean apagar(UUID id, UUID salaoId);
}
