package br.com.elife.repository;

import br.com.elife.entity.ConviteEntity;

import java.sql.Connection;
import java.util.List;
import java.util.UUID;

public interface ConviteRepositoryInterface {
    ConviteEntity buscarPorToken(String token);

    ConviteEntity travarPorToken(Connection c, String token);

    List<ConviteEntity> listarPendentes(UUID salaoId);

    long contarPendentes(Connection c, UUID salaoId);

    ConviteEntity inserir(Connection c, ConviteEntity convite);

    void marcarAceito(Connection c, UUID id, String aceitoPorSub);

    boolean cancelar(UUID id, UUID salaoId);
}
