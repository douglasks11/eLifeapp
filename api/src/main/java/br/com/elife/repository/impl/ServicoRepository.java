package br.com.elife.repository.impl;

import br.com.elife.entity.ServicoEntity;
import br.com.elife.repository.ServicoRepositoryInterface;
import br.com.elife.repository.support.JdbcRunner;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import static br.com.elife.constants.Querys.*;

@ApplicationScoped
public class ServicoRepository implements ServicoRepositoryInterface {

    private final JdbcRunner jdbc;

    @Inject
    public ServicoRepository(JdbcRunner jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ServicoEntity> listarDoMembro(UUID membroId) {
        return jdbc.queryList(QUERY_SERVICO_LISTA_MEMBRO, new Object[]{membroId}, ServicoRepository::toEntity);
    }

    @Override
    public List<ServicoEntity> listarDoSalao(UUID salaoId) {
        return jdbc.queryList(QUERY_SERVICO_LISTA_SALAO, new Object[]{salaoId}, ServicoRepository::toEntity);
    }

    @Override
    public ServicoEntity buscar(UUID id, UUID salaoId) {
        return jdbc.queryOne(QUERY_SERVICO_POR_ID, new Object[]{id, salaoId}, ServicoRepository::toEntity);
    }

    @Override
    public ServicoEntity inserir(ServicoEntity s) {
        return jdbc.queryOne(QUERY_SERVICO_INSERT, new Object[]{
                s.getSalaoId(), s.getMembroId(), s.getNome(), s.getCategoria(), s.getDescricao(),
                s.getDuracaoMin(), s.getIntervaloMin(), s.getPrecoCentavos(), s.getAtivo(), s.getRetornoDias()
        }, ServicoRepository::toEntity);
    }

    @Override
    public ServicoEntity atualizar(ServicoEntity s) {
        return jdbc.queryOne(QUERY_SERVICO_UPDATE, new Object[]{
                s.getNome(), s.getCategoria(), s.getDescricao(), s.getDuracaoMin(), s.getIntervaloMin(),
                s.getPrecoCentavos(), s.getAtivo(), s.getRetornoDias(), s.getId(), s.getSalaoId()
        }, ServicoRepository::toEntity);
    }

    @Override
    public boolean apagar(UUID id, UUID salaoId) {
        return jdbc.update(QUERY_SERVICO_DELETE, new Object[]{id, salaoId}) > 0;
    }

    static ServicoEntity toEntity(ResultSet rs) throws SQLException {
        return ServicoEntity.builder()
                .id(rs.getObject("id", UUID.class))
                .salaoId(rs.getObject("salao_id", UUID.class))
                .membroId(rs.getObject("membro_id", UUID.class))
                .nome(rs.getString("nome"))
                .categoria(rs.getString("categoria"))
                .descricao(rs.getString("descricao"))
                .duracaoMin(rs.getInt("duracao_min"))
                .intervaloMin(rs.getInt("intervalo_min"))
                .precoCentavos(rs.getInt("preco_centavos"))
                .ativo(rs.getBoolean("ativo"))
                .retornoDias(rs.getObject("retorno_dias", Integer.class))
                .build();
    }
}
