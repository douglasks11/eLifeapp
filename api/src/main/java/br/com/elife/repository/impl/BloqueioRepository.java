package br.com.elife.repository.impl;

import br.com.elife.entity.BloqueioEntity;
import br.com.elife.repository.BloqueioRepositoryInterface;
import br.com.elife.repository.support.JdbcRunner;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static br.com.elife.constants.Querys.*;

@ApplicationScoped
public class BloqueioRepository implements BloqueioRepositoryInterface {

    private final JdbcRunner jdbc;

    @Inject
    public BloqueioRepository(JdbcRunner jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<BloqueioEntity> listarDoMembro(UUID membroId, LocalDateTime de, LocalDateTime ate) {
        return jdbc.queryList(QUERY_BLOQUEIO_LISTA_MEMBRO_JANELA, new Object[]{membroId, de, ate}, BloqueioRepository::toEntity);
    }

    @Override
    public List<BloqueioEntity> listarDoSalao(UUID salaoId, LocalDateTime de, LocalDateTime ate) {
        return jdbc.queryList(QUERY_BLOQUEIO_LISTA_SALAO_JANELA, new Object[]{salaoId, de, ate}, BloqueioRepository::toEntity);
    }

    @Override
    public BloqueioEntity buscar(UUID id) {
        return jdbc.queryOne(QUERY_BLOQUEIO_POR_ID, new Object[]{id}, BloqueioRepository::toEntity);
    }

    @Override
    public BloqueioEntity inserir(BloqueioEntity b) {
        return jdbc.queryOne(QUERY_BLOQUEIO_INSERT, new Object[]{
                b.getMembroId(), b.getTipo(), b.getInicio(), b.getFim(), b.getMotivo(), b.getCriadoPorSub()
        }, BloqueioRepository::toEntity);
    }

    @Override
    public void apagar(UUID id) {
        jdbc.update(QUERY_BLOQUEIO_DELETE, new Object[]{id});
    }

    static BloqueioEntity toEntity(ResultSet rs) throws SQLException {
        return BloqueioEntity.builder()
                .id(rs.getObject("id", UUID.class))
                .membroId(rs.getObject("membro_id", UUID.class))
                .tipo(rs.getString("tipo"))
                .inicio(rs.getObject("inicio", LocalDateTime.class))
                .fim(rs.getObject("fim", LocalDateTime.class))
                .motivo(rs.getString("motivo"))
                .criadoPorSub(rs.getString("criado_por_sub"))
                .build();
    }
}
