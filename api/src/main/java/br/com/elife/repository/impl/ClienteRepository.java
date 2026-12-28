package br.com.elife.repository.impl;

import br.com.elife.entity.ClienteEntity;
import br.com.elife.repository.ClienteRepositoryInterface;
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
public class ClienteRepository implements ClienteRepositoryInterface {

    private final JdbcRunner jdbc;

    @Inject
    public ClienteRepository(JdbcRunner jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ClienteEntity> listarDoSalao(UUID salaoId) {
        return jdbc.queryList(QUERY_CLIENTE_LISTA_SALAO, new Object[]{salaoId}, ClienteRepository::toEntity);
    }

    @Override
    public ClienteEntity inserir(Connection c, ClienteEntity cl) {
        return jdbc.queryOneOn(c, QUERY_CLIENTE_INSERT, new Object[]{
                cl.getSalaoId(), cl.getNome(), cl.getTelefone(), cl.getEmail(), cl.getUsuarioSub(), cl.getObservacoes(),
                Boolean.TRUE.equals(cl.getAceitaMensagens())
        }, ClienteRepository::toEntity);
    }

    @Override
    public ClienteEntity inserir(ClienteEntity cl) {
        return jdbc.queryOne(QUERY_CLIENTE_INSERT, new Object[]{
                cl.getSalaoId(), cl.getNome(), cl.getTelefone(), cl.getEmail(), cl.getUsuarioSub(), cl.getObservacoes(),
                Boolean.TRUE.equals(cl.getAceitaMensagens())
        }, ClienteRepository::toEntity);
    }

    @Override
    public ClienteEntity buscar(UUID id, UUID salaoId) {
        return jdbc.queryOne(QUERY_CLIENTE_POR_ID, new Object[]{id, salaoId}, ClienteRepository::toEntity);
    }

    @Override
    public List<ClienteEntity> listarPorTelefone(UUID salaoId, String telefone) {
        String digitos = telefone == null ? "" : telefone.replaceAll("\\D", "");
        if (digitos.isEmpty()) return List.of();
        return jdbc.queryList(QUERY_CLIENTE_POR_TELEFONE, new Object[]{salaoId, digitos}, ClienteRepository::toEntity);
    }

    @Override
    public ClienteEntity buscarPorUsuario(UUID salaoId, String usuarioSub) {
        return jdbc.queryOne(QUERY_CLIENTE_POR_USUARIO, new Object[]{salaoId, usuarioSub}, ClienteRepository::toEntity);
    }

    @Override
    public ClienteEntity atualizarFicha(ClienteEntity cl) {
        return jdbc.queryOne(QUERY_CLIENTE_UPDATE_FICHA, new Object[]{
                cl.getNome(), cl.getTelefone(), cl.getEmail(), cl.getObservacoes(), cl.getDataNascimento(),
                cl.getEtiquetas() == null ? new String[0] : cl.getEtiquetas().toArray(String[]::new),
                cl.getComoConheceu(), Boolean.TRUE.equals(cl.getAceitaMensagens()), cl.getCuidados(), cl.getCuidados(),
                cl.getId(), cl.getSalaoId()
        }, ClienteRepository::toEntity);
    }

    @Override
    public void atualizarFoto(UUID id, UUID salaoId, String fotoKey) {
        jdbc.update(QUERY_CLIENTE_UPDATE_FOTO, new Object[]{fotoKey, id, salaoId});
    }

    @Override
    public void marcarAceitaMensagens(UUID id) {
        jdbc.update(QUERY_CLIENTE_ACEITA_MENSAGENS, new Object[]{id});
    }

    static ClienteEntity toEntity(ResultSet rs) throws SQLException {
        return ClienteEntity.builder()
                .id(rs.getObject("id", UUID.class))
                .salaoId(rs.getObject("salao_id", UUID.class))
                .nome(rs.getString("nome"))
                .telefone(rs.getString("telefone"))
                .email(rs.getString("email"))
                .usuarioSub(rs.getString("usuario_sub"))
                .observacoes(rs.getString("observacoes"))
                .criadoEm(rs.getObject("criado_em", OffsetDateTime.class))
                .dataNascimento(rs.getObject("data_nascimento", java.time.LocalDate.class))
                .etiquetas(rs.getArray("etiquetas") == null ? java.util.List.of()
                        : java.util.List.of((String[]) rs.getArray("etiquetas").getArray()))
                .comoConheceu(rs.getString("como_conheceu"))
                .aceitaMensagens(rs.getBoolean("aceita_mensagens"))
                .cuidados(rs.getString("cuidados"))
                .cuidadosConsentidoEm(rs.getObject("cuidados_consentido_em", OffsetDateTime.class))
                .fotoKey(rs.getString("foto_key"))
                .build();
    }
}
