package br.com.elife.repository.impl;

import br.com.elife.agenda.MotorDisponibilidade.Periodo;
import br.com.elife.entity.AgendamentoEntity;
import br.com.elife.repository.AgendamentoRepositoryInterface;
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
public class AgendamentoRepository implements AgendamentoRepositoryInterface {

    private static final String SQLSTATE_EXCLUSAO = "23P01";

    private final JdbcRunner jdbc;

    @Inject
    public AgendamentoRepository(JdbcRunner jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public AgendamentoEntity buscar(UUID id, UUID salaoId) {
        return jdbc.queryOne(QUERY_AGENDAMENTO_POR_ID, new Object[]{id, salaoId}, AgendamentoRepository::toEntity);
    }

    @Override
    public AgendamentoEntity buscarPorToken(String token) {
        return jdbc.queryOne(QUERY_AGENDAMENTO_POR_TOKEN, new Object[]{token}, AgendamentoRepository::toEntity);
    }

    @Override
    public List<AgendamentoEntity> janelaDoSalao(UUID salaoId, LocalDateTime de, LocalDateTime ate) {
        return jdbc.queryList(QUERY_AGENDAMENTO_JANELA_SALAO, new Object[]{salaoId, ate, de}, AgendamentoRepository::toEntity);
    }

    @Override
    public List<AgendamentoEntity> doUsuario(String usuarioSub) {
        return jdbc.queryList(QUERY_AGENDAMENTO_DO_USUARIO, new Object[]{usuarioSub}, AgendamentoRepository::toEntity);
    }

    @Override
    public List<Periodo> ocupados(UUID membroId, LocalDateTime de, LocalDateTime ate, UUID exceto) {
        return jdbc.queryList(QUERY_AGENDAMENTO_OCUPADOS_MEMBRO, new Object[]{membroId, ate, de, exceto, exceto},
                rs -> new Periodo(rs.getObject("inicio", LocalDateTime.class), rs.getObject("fim_ocupado", LocalDateTime.class)));
    }

    @Override
    public UUID inserir(AgendamentoEntity a) {
        try {
            return jdbc.queryOne(QUERY_AGENDAMENTO_INSERT, new Object[]{
                    a.getSalaoId(), a.getMembroId(), a.getClienteId(), a.getServicoId(), a.getServicoNome(),
                    a.getDuracaoMin(), a.getPrecoCentavos(), a.getInicio(), a.getFim(), a.getFimOcupado(),
                    a.getOrigem(), Boolean.TRUE.equals(a.getEncaixe()), a.getObservacoes(), a.getTokenCliente(), a.getCriadoPorSub(),
                    a.getCupomId(), a.getDescontoCentavos() == null ? 0 : a.getDescontoCentavos()
            }, rs -> rs.getObject("id", UUID.class));
        } catch (JdbcRunner.JdbcException e) {
            throw traduzir(e);
        }
    }

    @Override
    public void atualizarHorario(AgendamentoEntity a) {
        try {
            jdbc.update(QUERY_AGENDAMENTO_UPDATE_HORARIO, new Object[]{
                    a.getMembroId(), a.getInicio(), a.getFim(), a.getFimOcupado(), Boolean.TRUE.equals(a.getEncaixe()),
                    a.getId(), a.getSalaoId()
            });
        } catch (JdbcRunner.JdbcException e) {
            throw traduzir(e);
        }
    }

    @Override
    public void atualizarStatus(UUID id, UUID salaoId, String status) {
        try {
            jdbc.update(QUERY_AGENDAMENTO_UPDATE_STATUS, new Object[]{status, id, salaoId});
        } catch (JdbcRunner.JdbcException e) {
            throw traduzir(e);
        }
    }

    @Override
    public long futurosDoMembro(UUID membroId, LocalDateTime aPartirDe) {
        return jdbc.queryOne(QUERY_AGENDAMENTO_CONTA_FUTUROS_MEMBRO, new Object[]{membroId, aPartirDe}, rs -> rs.getLong(1));
    }

    private static RuntimeException traduzir(JdbcRunner.JdbcException e) {
        if (e.getCause() instanceof SQLException sql && SQLSTATE_EXCLUSAO.equals(sql.getSQLState())) {
            return new HorarioOcupadoException();
        }
        return e;
    }

    static AgendamentoEntity toEntity(ResultSet rs) throws SQLException {
        return AgendamentoEntity.builder()
                .id(rs.getObject("id", UUID.class))
                .salaoId(rs.getObject("salao_id", UUID.class))
                .membroId(rs.getObject("membro_id", UUID.class))
                .clienteId(rs.getObject("cliente_id", UUID.class))
                .servicoId(rs.getObject("servico_id", UUID.class))
                .servicoNome(rs.getString("servico_nome"))
                .duracaoMin(rs.getInt("duracao_min"))
                .precoCentavos(rs.getInt("preco_centavos"))
                .inicio(rs.getObject("inicio", LocalDateTime.class))
                .fim(rs.getObject("fim", LocalDateTime.class))
                .fimOcupado(rs.getObject("fim_ocupado", LocalDateTime.class))
                .status(rs.getString("status"))
                .origem(rs.getString("origem"))
                .encaixe(rs.getBoolean("encaixe"))
                .observacoes(rs.getString("observacoes"))
                .tokenCliente(rs.getString("token_cliente"))
                .criadoPorSub(rs.getString("criado_por_sub"))
                .membroNome(rs.getString("membro_nome"))
                .clienteNome(rs.getString("cliente_nome"))
                .clienteTelefone(rs.getString("cliente_telefone"))
                .cupomId(rs.getObject("cupom_id", UUID.class))
                .descontoCentavos(rs.getInt("desconto_centavos"))
                .cupomCodigo(rs.getString("cupom_codigo"))
                .build();
    }
}
