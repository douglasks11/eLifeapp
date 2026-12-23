package br.com.elife.repository.impl;

import br.com.elife.entity.CupomEntity;
import br.com.elife.entity.FidelidadeEntity;
import br.com.elife.repository.PromocaoRepositoryInterface;
import br.com.elife.repository.support.JdbcRunner;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static br.com.elife.constants.Querys.*;

@ApplicationScoped
public class PromocaoRepository implements PromocaoRepositoryInterface {

    private final JdbcRunner jdbc;

    @Inject
    public PromocaoRepository(JdbcRunner jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<CupomEntity> listar(UUID salaoId) {
        return jdbc.queryList(QUERY_CUPOM_LISTA, new Object[]{salaoId}, PromocaoRepository::toCupom);
    }

    @Override
    public CupomEntity buscar(UUID id, UUID salaoId) {
        return jdbc.queryOne(QUERY_CUPOM_POR_ID, new Object[]{id, salaoId}, PromocaoRepository::toCupom);
    }

    @Override
    public CupomEntity buscarPorCodigo(UUID salaoId, String codigo) {
        return jdbc.queryOne(QUERY_CUPOM_POR_CODIGO, new Object[]{salaoId, codigo}, PromocaoRepository::toCupom);
    }

    @Override
    public List<CupomEntity> doCliente(UUID clienteId) {
        return jdbc.queryList(QUERY_CUPOM_DO_CLIENTE, new Object[]{clienteId}, PromocaoRepository::toCupom);
    }

    @Override
    public UUID inserir(CupomEntity c) {
        return jdbc.queryOne(QUERY_CUPOM_INSERT, new Object[]{
                c.getSalaoId(), c.getCodigo(), c.getDescricao(), c.getTipo(), c.getValor(), c.getValidoDe(), c.getValidoAte(),
                c.getLimiteUsos(), c.getLimitePorCliente(), c.getMinimoCentavos(), textos(c.getCategorias()), inteiros(c.getDiasSemana()),
                Boolean.TRUE.equals(c.getSoPrimeiraVisita()), c.getCor(), !Boolean.FALSE.equals(c.getAtivo()), c.getOrigem(), c.getClienteId()
        }, rs -> rs.getObject("id", UUID.class));
    }

    @Override
    public boolean atualizar(CupomEntity c) {
        return jdbc.update(QUERY_CUPOM_UPDATE, new Object[]{
                c.getCodigo(), c.getDescricao(), c.getTipo(), c.getValor(), c.getValidoDe(), c.getValidoAte(), c.getLimiteUsos(),
                c.getLimitePorCliente(), c.getMinimoCentavos(), textos(c.getCategorias()), inteiros(c.getDiasSemana()),
                Boolean.TRUE.equals(c.getSoPrimeiraVisita()), c.getCor(), !Boolean.FALSE.equals(c.getAtivo()), c.getId(), c.getSalaoId()
        }) > 0;
    }

    @Override
    public boolean apagar(UUID id, UUID salaoId) {
        return jdbc.update(QUERY_CUPOM_DELETE, new Object[]{id, salaoId}) > 0;
    }

    @Override
    public int usosDoCliente(UUID cupomId, UUID clienteId) {
        return jdbc.queryOne(QUERY_CUPOM_USOS_CLIENTE, new Object[]{cupomId, clienteId}, rs -> rs.getInt(1));
    }

    @Override
    public boolean clienteJaVeio(UUID clienteId) {
        return jdbc.queryOne(QUERY_CLIENTE_JA_VEIO, new Object[]{clienteId}, rs -> rs.getInt(1)) > 0;
    }

    @Override
    public FidelidadeEntity fidelidade(UUID salaoId) {
        return jdbc.queryOne(QUERY_FIDELIDADE_POR_SALAO, new Object[]{salaoId}, rs -> FidelidadeEntity.builder()
                .salaoId(rs.getObject("salao_id", UUID.class))
                .ativo(rs.getBoolean("ativo"))
                .nome(rs.getString("nome"))
                .visitas(rs.getInt("visitas"))
                .tipo(rs.getString("tipo"))
                .valor(rs.getInt("valor"))
                .validadeDias(rs.getInt("validade_dias"))
                .minimoCentavos(rs.getInt("minimo_centavos"))
                .contaDesde(rs.getObject("conta_desde", LocalDate.class))
                .build());
    }

    @Override
    public void salvarFidelidade(FidelidadeEntity f) {
        jdbc.update(QUERY_FIDELIDADE_SALVAR, new Object[]{
                f.getSalaoId(), Boolean.TRUE.equals(f.getAtivo()), f.getNome(), f.getVisitas(), f.getTipo(), f.getValor(),
                f.getValidadeDias(), f.getMinimoCentavos(), f.getContaDesde()
        });
    }

    @Override
    public List<Contagem> contagens(FidelidadeEntity f) {
        return jdbc.queryList(QUERY_FIDELIDADE_CONTAGEM, new Object[]{f.getContaDesde(), f.getMinimoCentavos(), f.getSalaoId()},
                rs -> new Contagem(rs.getObject("id", UUID.class), rs.getString("nome"), rs.getString("telefone"),
                        rs.getInt("elegiveis"), rs.getInt("premios")));
    }

    @Override
    public void registrarPremio(UUID salaoId, UUID clienteId, UUID cupomId) {
        jdbc.update(QUERY_FIDELIDADE_PREMIO_INSERT, new Object[]{salaoId, clienteId, cupomId});
    }

    @Override
    public Totais totais(UUID salaoId) {
        return jdbc.queryOne(QUERY_FIDELIDADE_TOTAIS, new Object[]{salaoId}, rs -> new Totais(rs.getInt("emitidos"), rs.getInt("usados")));
    }

    private static String[] textos(List<String> l) {
        return l == null ? new String[0] : l.toArray(String[]::new);
    }

    private static Integer[] inteiros(List<Integer> l) {
        return l == null ? new Integer[0] : l.toArray(Integer[]::new);
    }

    static CupomEntity toCupom(ResultSet rs) throws SQLException {
        Array cats = rs.getArray("categorias");
        Array dias = rs.getArray("dias_semana");
        return CupomEntity.builder()
                .id(rs.getObject("id", UUID.class))
                .salaoId(rs.getObject("salao_id", UUID.class))
                .codigo(rs.getString("codigo"))
                .descricao(rs.getString("descricao"))
                .tipo(rs.getString("tipo"))
                .valor(rs.getInt("valor"))
                .validoDe(rs.getObject("valido_de", LocalDate.class))
                .validoAte(rs.getObject("valido_ate", LocalDate.class))
                .limiteUsos((Integer) rs.getObject("limite_usos"))
                .limitePorCliente((Integer) rs.getObject("limite_por_cliente"))
                .minimoCentavos((Integer) rs.getObject("minimo_centavos"))
                .categorias(cats == null ? List.of() : Arrays.asList((String[]) cats.getArray()))
                .diasSemana(dias == null ? List.of() : Arrays.asList((Integer[]) dias.getArray()))
                .soPrimeiraVisita(rs.getBoolean("so_primeira_visita"))
                .cor(rs.getString("cor"))
                .ativo(rs.getBoolean("ativo"))
                .origem(rs.getString("origem"))
                .clienteId(rs.getObject("cliente_id", UUID.class))
                .criadoEm(rs.getObject("criado_em", OffsetDateTime.class))
                .usos(rs.getInt("usos"))
                .descontoTotalCentavos(rs.getLong("desconto_total"))
                .build();
    }
}
