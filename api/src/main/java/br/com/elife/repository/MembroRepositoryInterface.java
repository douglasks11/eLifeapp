package br.com.elife.repository;

import br.com.elife.entity.MembroEntity;

import java.sql.Connection;
import java.util.List;
import java.util.UUID;

public interface MembroRepositoryInterface {
    MembroEntity buscarPorSub(String usuarioSub);

    MembroEntity buscarPorSub(Connection c, String usuarioSub);

    MembroEntity buscarPorIdNoSalao(UUID id, UUID salaoId);

    List<MembroEntity> listarDoSalao(UUID salaoId);

    long contarProfissionais(Connection c, UUID salaoId);

    MembroEntity inserir(Connection c, MembroEntity membro);

    MembroEntity atualizarAtende(UUID id, UUID salaoId, boolean atende);

    boolean removerProfissional(UUID id, UUID salaoId);

    void atualizarFoto(UUID id, String fotoKey);

    void atualizarBio(UUID id, String bio);
}
