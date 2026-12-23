package br.com.elife.repository;

import br.com.elife.entity.BloqueioEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface BloqueioRepositoryInterface {
    List<BloqueioEntity> listarDoMembro(UUID membroId, LocalDateTime de, LocalDateTime ate);

    List<BloqueioEntity> listarDoSalao(UUID salaoId, LocalDateTime de, LocalDateTime ate);

    BloqueioEntity buscar(UUID id);

    BloqueioEntity inserir(BloqueioEntity bloqueio);

    void apagar(UUID id);
}
