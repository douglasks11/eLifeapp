package br.com.elife.repository.impl;

import br.com.elife.entity.JornadaIntervaloEntity;
import br.com.elife.repository.JornadaRepositoryInterface;
import br.com.elife.repository.support.JdbcRunner;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static br.com.elife.constants.Querys.*;

@ApplicationScoped
public class JornadaRepository implements JornadaRepositoryInterface {

    private final JdbcRunner jdbc;

    @Inject
    public JornadaRepository(JdbcRunner jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<JornadaIntervaloEntity> listarDoMembro(UUID membroId) {
        return jdbc.queryList(QUERY_JORNADA_LISTA_MEMBRO, new Object[]{membroId}, JornadaRepository::toEntity);
    }

    @Override
    public List<JornadaIntervaloEntity> listarDoSalao(UUID salaoId) {
        return jdbc.queryList(QUERY_JORNADA_LISTA_SALAO, new Object[]{salaoId}, JornadaRepository::toEntity);
    }

    @Override
    public void substituir(Connection c, UUID membroId, List<JornadaIntervaloEntity> faixas) {
        jdbc.updateOn(c, QUERY_JORNADA_DELETE_MEMBRO, new Object[]{membroId});
        for (JornadaIntervaloEntity f : faixas) {
            jdbc.updateOn(c, QUERY_JORNADA_INSERT, new Object[]{membroId, f.getDiaSemana().shortValue(), f.getInicio(), f.getFim()});
        }
    }

    static JornadaIntervaloEntity toEntity(ResultSet rs) throws SQLException {
        return JornadaIntervaloEntity.builder()
                .id(rs.getObject("id", UUID.class))
                .membroId(rs.getObject("membro_id", UUID.class))
                .diaSemana((int) rs.getShort("dia_semana"))
                .inicio(rs.getObject("inicio", LocalTime.class))
                .fim(rs.getObject("fim", LocalTime.class))
                .build();
    }
}
