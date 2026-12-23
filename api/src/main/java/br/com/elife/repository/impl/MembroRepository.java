package br.com.elife.repository.impl;

import br.com.elife.entity.MembroEntity;
import br.com.elife.repository.MembroRepositoryInterface;
import br.com.elife.repository.support.JdbcRunner;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static br.com.elife.constants.Querys.*;

@ApplicationScoped
public class MembroRepository implements MembroRepositoryInterface {

    private final JdbcRunner jdbc;

    @Inject
    public MembroRepository(JdbcRunner jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public MembroEntity buscarPorSub(String usuarioSub) {
        return jdbc.queryOne(QUERY_MEMBRO_POR_SUB, new Object[]{usuarioSub}, MembroRepository::toEntity);
    }

    @Override
    public MembroEntity buscarPorSub(Connection c, String usuarioSub) {
        return jdbc.queryOneOn(c, QUERY_MEMBRO_POR_SUB, new Object[]{usuarioSub}, MembroRepository::toEntity);
    }

    @Override
    public MembroEntity buscarPorIdNoSalao(UUID id, UUID salaoId) {
        return jdbc.queryOne(QUERY_MEMBRO_POR_ID_E_SALAO, new Object[]{id, salaoId}, MembroRepository::toEntity);
    }

    @Override
    public List<MembroEntity> listarDoSalao(UUID salaoId) {
        return jdbc.queryList(QUERY_MEMBRO_LISTA_SALAO, new Object[]{salaoId}, MembroRepository::toEntity);
    }

    @Override
    public long contarProfissionais(Connection c, UUID salaoId) {
        return jdbc.queryOneOn(c, QUERY_MEMBRO_CONTA_PROFISSIONAIS, new Object[]{salaoId}, rs -> rs.getLong(1));
    }

    @Override
    public MembroEntity inserir(Connection c, MembroEntity m) {
        return jdbc.queryOneOn(c, QUERY_MEMBRO_INSERT, new Object[]{
                m.getSalaoId(), m.getUsuarioSub(), m.getNome(), m.getEmail(), m.getPapel(),
                !Boolean.FALSE.equals(m.getAtende())
        }, MembroRepository::toEntity);
    }

    @Override
    public MembroEntity atualizarAtende(UUID id, UUID salaoId, boolean atende) {
        return jdbc.queryOne(QUERY_MEMBRO_UPDATE_ATENDE, new Object[]{atende, id, salaoId}, MembroRepository::toEntity);
    }

    @Override
    public boolean removerProfissional(UUID id, UUID salaoId) {
        return jdbc.update(QUERY_MEMBRO_DELETE, new Object[]{id, salaoId}) > 0;
    }

    @Override
    public void atualizarFoto(UUID id, String fotoKey) {
        jdbc.update(QUERY_MEMBRO_UPDATE_FOTO, new Object[]{fotoKey, id});
    }

    @Override
    public void atualizarBio(UUID id, String bio) {
        jdbc.update(QUERY_MEMBRO_UPDATE_BIO, new Object[]{bio, id});
    }

    static MembroEntity toEntity(ResultSet rs) throws SQLException {
        return MembroEntity.builder()
                .id(rs.getObject("id", UUID.class))
                .salaoId(rs.getObject("salao_id", UUID.class))
                .usuarioSub(rs.getString("usuario_sub"))
                .nome(rs.getString("nome"))
                .email(rs.getString("email"))
                .papel(rs.getString("papel"))
                .atende(rs.getBoolean("atende"))
                .criadoEm(rs.getObject("criado_em", OffsetDateTime.class))
                .fotoKey(rs.getString("foto_key"))
                .bio(rs.getString("bio"))
                .build();
    }
}
