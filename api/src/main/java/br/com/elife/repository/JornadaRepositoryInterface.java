package br.com.elife.repository;

import br.com.elife.entity.JornadaIntervaloEntity;

import java.sql.Connection;
import java.util.List;
import java.util.UUID;

public interface JornadaRepositoryInterface {
    List<JornadaIntervaloEntity> listarDoMembro(UUID membroId);

    List<JornadaIntervaloEntity> listarDoSalao(UUID salaoId);

    /** Troca a semana inteira do membro numa transação. */
    void substituir(Connection c, UUID membroId, List<JornadaIntervaloEntity> faixas);
}
