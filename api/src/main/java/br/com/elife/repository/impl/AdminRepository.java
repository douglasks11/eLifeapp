package br.com.elife.repository.impl;

import br.com.elife.dto.response.*;
import br.com.elife.repository.AdminRepositoryInterface;
import br.com.elife.repository.support.JdbcRunner;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static br.com.elife.constants.Querys.*;

@ApplicationScoped
public class AdminRepository implements AdminRepositoryInterface {

    static final int POR_PAGINA = 30;

    private final JdbcRunner jdbc;

    @Inject
    public AdminRepository(JdbcRunner jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public AdminResumoResponse.Numeros numeros() {
        return jdbc.queryOne(QUERY_ADMIN_NUMEROS, new Object[]{}, rs -> new AdminResumoResponse.Numeros(
                rs.getLong("saloes"), rs.getLong("saloes_30d"), rs.getLong("saloes_ativos"), rs.getLong("clientes"),
                rs.getLong("cadastros"), rs.getLong("mais_de_um"), rs.getLong("contas"), rs.getLong("contas_30d"),
                rs.getLong("profissionais"), rs.getLong("agendamentos"), rs.getLong("agendamentos_30d"),
                rs.getLong("pelo_link_30d"), rs.getLong("faltas_30d"), rs.getLong("valor_30d")));
    }

    @Override
    public List<AdminResumoResponse.Estado> estados() {
        return jdbc.queryList(QUERY_ADMIN_ESTADOS, new Object[]{}, rs -> new AdminResumoResponse.Estado(
                rs.getString("regiao"), rs.getString("uf"), rs.getLong("saloes"), rs.getLong("clientes")));
    }

    @Override
    public List<AdminResumoResponse.Mes> meses() {
        return jdbc.queryList(QUERY_ADMIN_MESES, new Object[]{}, rs -> new AdminResumoResponse.Mes(
                rs.getString("mes"), rs.getLong("agendamentos"), rs.getLong("saloes"), rs.getLong("contas")));
    }

    @Override
    public AdminPaginaResponse<AdminSalaoResponse> saloes(String busca, String regiao, int pagina) {
        return paginar(QUERY_ADMIN_SALOES, new Object[]{busca, regiao, regiao, POR_PAGINA, pagina * POR_PAGINA}, AdminRepository::toSalao);
    }

    @Override
    public AdminSalaoResponse salao(UUID id) {
        return jdbc.queryOne(QUERY_ADMIN_SALAO, new Object[]{id}, AdminRepository::toSalao);
    }

    @Override
    public AdminPaginaResponse<AdminClienteResponse> clientes(String busca, UUID salaoId, int pagina) {
        String digitos = busca.replaceAll("\\D", "");
        return paginar(QUERY_ADMIN_CLIENTES, new Object[]{
                salaoId, salaoId, busca, digitos, digitos, POR_PAGINA, pagina * POR_PAGINA}, rs -> new AdminClienteResponse(
                rs.getString("nome"), rs.getString("telefone"), rs.getBoolean("tem_conta"), rs.getLong("visitas"),
                rs.getObject("ultimo", LocalDateTime.class),
                new JsonArray(rs.getString("saloes")).stream().map(JsonObject.class::cast).map(o -> new AdminClienteResponse.Salao(
                        UUID.fromString(o.getString("id")), o.getString("nome"), o.getLong("visitas"))).toList()));
    }

    @Override
    public AdminPaginaResponse<AdminContaResponse> contas(String busca, boolean excluidas, int pagina) {
        return paginar(QUERY_ADMIN_CONTAS, new Object[]{excluidas, busca, POR_PAGINA, pagina * POR_PAGINA}, rs -> new AdminContaResponse(
                rs.getObject("id", UUID.class), rs.getString("nome"), rs.getString("email"), rs.getBoolean("sistema_admin"),
                rs.getString("papel"), rs.getObject("salao_id", UUID.class), rs.getString("salao_nome"), rs.getLong("cadastros"),
                rs.getObject("criado_em", OffsetDateTime.class), rs.getObject("ultimo_acesso", OffsetDateTime.class),
                rs.getObject("excluido_em", OffsetDateTime.class)));
    }

    @Override
    public boolean excluirSalao(Connection c, UUID id) {
        return jdbc.updateOn(c, QUERY_ADMIN_SALAO_DELETE, new Object[]{id}) > 0;
    }

    @Override
    public boolean removerProfissional(Connection c, UUID membroId) {
        return jdbc.updateOn(c, QUERY_ADMIN_PROFISSIONAL_DELETE, new Object[]{membroId}) > 0;
    }

    /** O total vem em cada linha (COUNT(*) OVER), então uma página além do fim volta vazia e com total 0. */
    private <T> AdminPaginaResponse<T> paginar(String sql, Object[] params, JdbcRunner.RowMapper<T> mapper) {
        long[] total = {0};
        List<T> itens = jdbc.queryList(sql, params, rs -> {
            total[0] = rs.getLong("total");
            return mapper.map(rs);
        });
        return new AdminPaginaResponse<>(itens, total[0]);
    }

    private static AdminSalaoResponse toSalao(ResultSet rs) throws SQLException {
        return new AdminSalaoResponse(rs.getObject("id", UUID.class), rs.getString("nome"), rs.getString("slug"),
                rs.getString("telefone"), rs.getString("cidade"), rs.getString("uf"), rs.getObject("criado_em", OffsetDateTime.class),
                rs.getString("master_nome"), rs.getString("master_email"), rs.getInt("profissionais"), rs.getLong("clientes"),
                rs.getLong("agendamentos_30d"), rs.getObject("ultimo", LocalDateTime.class));
    }
}
