package br.com.elife.repository.impl;

import br.com.elife.entity.ClienteNotaEntity;
import br.com.elife.entity.ClienteResumoEntity;
import br.com.elife.repository.CrmRepositoryInterface;
import br.com.elife.repository.support.JdbcRunner;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static br.com.elife.constants.Querys.*;

@ApplicationScoped
public class CrmRepository implements CrmRepositoryInterface {

    private final JdbcRunner jdbc;

    @Inject
    public CrmRepository(JdbcRunner jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ClienteResumoEntity> resumos(UUID salaoId, LocalDateTime agora) {
        return jdbc.queryList(QUERY_CRM_RESUMOS, new Object[]{agora, salaoId}, rs -> ClienteResumoEntity.builder()
                .cliente(ClienteRepository.toEntity(rs))
                .visitas(rs.getInt("visitas"))
                .gastoCentavos(rs.getLong("gasto"))
                .primeiraVisita(ldt(rs.getTimestamp("primeira_visita")))
                .ultimaVisita(ldt(rs.getTimestamp("ultima_visita")))
                .proximo(ldt(rs.getTimestamp("proximo")))
                .faltas(rs.getInt("faltas"))
                .profissionalPreferido(rs.getString("profissional_preferido"))
                .fotoKey(rs.getString("foto_key"))
                .build());
    }

    @Override
    public List<Retorno> retornos(UUID salaoId) {
        return jdbc.queryList(QUERY_CRM_RETORNOS, new Object[]{salaoId}, rs -> new Retorno(
                rs.getObject("cliente_id", UUID.class), rs.getString("servico_nome"),
                ldt(rs.getTimestamp("inicio")), rs.getInt("retorno_dias")));
    }

    @Override
    public List<ItemHistorico> historico(UUID clienteId, UUID salaoId) {
        return jdbc.queryList(QUERY_CRM_HISTORICO_CLIENTE, new Object[]{clienteId, salaoId}, rs -> new ItemHistorico(
                rs.getObject("id", UUID.class), ldt(rs.getTimestamp("inicio")), rs.getString("servico_nome"),
                rs.getInt("preco_centavos"), rs.getString("status"), rs.getString("origem"), rs.getString("membro_nome")));
    }

    @Override
    public List<ClienteNotaEntity> notas(UUID clienteId, UUID salaoId) {
        return jdbc.queryList(QUERY_NOTA_LISTA_CLIENTE, new Object[]{clienteId, salaoId}, CrmRepository::nota);
    }

    @Override
    public ClienteNotaEntity buscarNota(UUID id, UUID salaoId) {
        return jdbc.queryOne(QUERY_NOTA_POR_ID, new Object[]{id, salaoId}, CrmRepository::nota);
    }

    @Override
    public ClienteNotaEntity inserirNota(ClienteNotaEntity n) {
        return jdbc.queryOne(QUERY_NOTA_INSERT, new Object[]{
                n.getSalaoId(), n.getClienteId(), n.getAutorSub(), n.getAutorNome(), n.getTexto()
        }, CrmRepository::nota);
    }

    @Override
    public boolean apagarNota(UUID id, UUID salaoId) {
        return jdbc.update(QUERY_NOTA_DELETE, new Object[]{id, salaoId}) > 0;
    }

    private static ClienteNotaEntity nota(ResultSet rs) throws SQLException {
        return ClienteNotaEntity.builder()
                .id(rs.getObject("id", UUID.class))
                .salaoId(rs.getObject("salao_id", UUID.class))
                .clienteId(rs.getObject("cliente_id", UUID.class))
                .autorSub(rs.getString("autor_sub"))
                .autorNome(rs.getString("autor_nome"))
                .texto(rs.getString("texto"))
                .criadoEm(rs.getObject("criado_em", OffsetDateTime.class))
                .build();
    }

    private static LocalDateTime ldt(Timestamp t) {
        return t == null ? null : t.toLocalDateTime();
    }
}
