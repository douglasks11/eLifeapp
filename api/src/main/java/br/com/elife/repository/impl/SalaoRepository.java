package br.com.elife.repository.impl;

import br.com.elife.entity.SalaoEntity;
import br.com.elife.repository.SalaoRepositoryInterface;
import br.com.elife.repository.support.JdbcRunner;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.UUID;

import static br.com.elife.constants.Querys.*;

@ApplicationScoped
public class SalaoRepository implements SalaoRepositoryInterface {

    private final JdbcRunner jdbc;

    @Inject
    public SalaoRepository(JdbcRunner jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public SalaoEntity buscarPorId(UUID id) {
        return jdbc.queryOne(QUERY_SALAO_POR_ID, new Object[]{id}, SalaoRepository::toEntity);
    }

    @Override
    public SalaoEntity travarPorId(Connection c, UUID id) {
        return jdbc.queryOneOn(c, QUERY_SALAO_POR_ID_LOCK, new Object[]{id}, SalaoRepository::toEntity);
    }

    @Override
    public boolean slugExiste(String slug) {
        return jdbc.queryOne(QUERY_SALAO_SLUG_EXISTE, new Object[]{slug}, rs -> 1) != null;
    }

    @Override
    public SalaoEntity inserir(Connection c, SalaoEntity s) {
        return jdbc.queryOneOn(c, QUERY_SALAO_INSERT, new Object[]{
                s.getNome(), s.getSlug(), s.getPublico(), s.getTelefone(), s.getEndereco(),
                s.getCidade(), s.getUf(), Boolean.TRUE.equals(s.getDemo())
        }, SalaoRepository::toEntity);
    }

    @Override
    public SalaoEntity atualizar(SalaoEntity s) {
        return jdbc.queryOne(QUERY_SALAO_UPDATE, new Object[]{
                s.getNome(), s.getPublico(), s.getTelefone(), s.getEndereco(), s.getCidade(), s.getUf(), s.getId()
        }, SalaoRepository::toEntity);
    }

    @Override
    public SalaoEntity atualizarRegras(UUID id, int minHoras, int maxDias) {
        return jdbc.queryOne(QUERY_SALAO_UPDATE_REGRAS, new Object[]{minHoras, maxDias, id}, SalaoRepository::toEntity);
    }

    @Override
    public SalaoEntity atualizarAparencia(SalaoEntity s) {
        return jdbc.queryOne(QUERY_SALAO_UPDATE_APARENCIA, new Object[]{
                s.getCapaKey(), s.getFundo(), s.getFundoKey(), s.getId()}, SalaoRepository::toEntity);
    }

    @Override
    public SalaoEntity buscarPorSlug(String slug) {
        return jdbc.queryOne(QUERY_SALAO_POR_SLUG, new Object[]{slug}, SalaoRepository::toEntity);
    }

    @Override
    public boolean demoExiste() {
        return jdbc.queryOne(QUERY_SALAO_DEMO_EXISTE, new Object[]{}, rs -> 1) != null;
    }

    @Override
    public int apagarDadosDemo(Connection c) {
        return jdbc.updateOn(c, QUERY_SALAO_DELETE_DEMO, new Object[]{});
    }

    static SalaoEntity toEntity(ResultSet rs) throws SQLException {
        return SalaoEntity.builder()
                .id(rs.getObject("id", UUID.class))
                .nome(rs.getString("nome"))
                .slug(rs.getString("slug"))
                .publico(rs.getString("publico"))
                .telefone(rs.getString("telefone"))
                .endereco(rs.getString("endereco"))
                .cidade(rs.getString("cidade"))
                .uf(rs.getString("uf"))
                .demo(rs.getBoolean("demo"))
                .fuso(rs.getString("fuso"))
                .antecedenciaMinHoras(rs.getInt("antecedencia_min_horas"))
                .antecedenciaMaxDias(rs.getInt("antecedencia_max_dias"))
                .capaKey(rs.getString("capa_key"))
                .fundo(rs.getString("fundo"))
                .fundoKey(rs.getString("fundo_key"))
                .criadoEm(rs.getObject("criado_em", OffsetDateTime.class))
                .atualizadoEm(rs.getObject("atualizado_em", OffsetDateTime.class))
                .build();
    }
}
