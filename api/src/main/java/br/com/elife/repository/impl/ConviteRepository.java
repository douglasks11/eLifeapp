package br.com.elife.repository.impl;

import br.com.elife.entity.ConviteEntity;
import br.com.elife.repository.ConviteRepositoryInterface;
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
public class ConviteRepository implements ConviteRepositoryInterface {

    private final JdbcRunner jdbc;

    @Inject
    public ConviteRepository(JdbcRunner jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public ConviteEntity buscarPorToken(String token) {
        return jdbc.queryOne(QUERY_CONVITE_POR_TOKEN, new Object[]{token}, ConviteRepository::toEntity);
    }

    @Override
    public ConviteEntity travarPorToken(Connection c, String token) {
        return jdbc.queryOneOn(c, QUERY_CONVITE_POR_TOKEN_LOCK, new Object[]{token}, ConviteRepository::toEntity);
    }

    @Override
    public List<ConviteEntity> listarPendentes(UUID salaoId) {
        return jdbc.queryList(QUERY_CONVITE_PENDENTES_SALAO, new Object[]{salaoId}, ConviteRepository::toEntity);
    }

    @Override
    public long contarPendentes(Connection c, UUID salaoId) {
        return jdbc.queryOneOn(c, QUERY_CONVITE_CONTA_PENDENTES, new Object[]{salaoId}, rs -> rs.getLong(1));
    }

    @Override
    public ConviteEntity inserir(Connection c, ConviteEntity cv) {
        return jdbc.queryOneOn(c, QUERY_CONVITE_INSERT, new Object[]{
                cv.getSalaoId(), cv.getNome(), cv.getEmail(), cv.getToken(), cv.getCriadoPorSub(), cv.getExpiraEm()
        }, ConviteRepository::toEntity);
    }

    @Override
    public void marcarAceito(Connection c, UUID id, String aceitoPorSub) {
        jdbc.updateOn(c, QUERY_CONVITE_ACEITAR, new Object[]{aceitoPorSub, id});
    }

    @Override
    public boolean cancelar(UUID id, UUID salaoId) {
        return jdbc.update(QUERY_CONVITE_CANCELAR, new Object[]{id, salaoId}) > 0;
    }

    static ConviteEntity toEntity(ResultSet rs) throws SQLException {
        return ConviteEntity.builder()
                .id(rs.getObject("id", UUID.class))
                .salaoId(rs.getObject("salao_id", UUID.class))
                .nome(rs.getString("nome"))
                .email(rs.getString("email"))
                .token(rs.getString("token"))
                .status(rs.getString("status"))
                .criadoPorSub(rs.getString("criado_por_sub"))
                .criadoEm(rs.getObject("criado_em", OffsetDateTime.class))
                .expiraEm(rs.getObject("expira_em", OffsetDateTime.class))
                .aceitoPorSub(rs.getString("aceito_por_sub"))
                .aceitoEm(rs.getObject("aceito_em", OffsetDateTime.class))
                .build();
    }
}
