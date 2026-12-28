package br.com.elife.repository.impl;

import br.com.elife.entity.UsuarioEntity;
import br.com.elife.exception.RegraNegocioException;
import br.com.elife.repository.UsuarioRepositoryInterface;
import br.com.elife.repository.support.JdbcRunner;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.util.UUID;

import static br.com.elife.constants.Querys.*;

@ApplicationScoped
public class UsuarioRepository implements UsuarioRepositoryInterface {

    private final JdbcRunner jdbc;

    @Inject
    public UsuarioRepository(JdbcRunner jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Acesso registrarAcesso(String sub, String nome, String email) {
        Acesso a = jdbc.queryOne(QUERY_USUARIO_REGISTRAR_ACESSO, new Object[]{sub, nome, email},
                rs -> new Acesso(rs.getObject("id", UUID.class), rs.getBoolean("sistema_admin"), rs.getString("foto_key")));
        // O upsert não toca em conta excluída, então nada volta.
        if (a == null) throw new RegraNegocioException("conta_excluida", "Esta conta foi excluída do elifee.");
        return a;
    }

    @Override
    public boolean sistemaAdmin(String sub) {
        return jdbc.queryOne(QUERY_USUARIO_SISTEMA_ADMIN, new Object[]{sub}, rs -> 1) != null;
    }

    @Override
    public boolean atualizarFoto(UUID id, String fotoKey) {
        return jdbc.update(QUERY_USUARIO_UPDATE_FOTO, new Object[]{fotoKey, id}) > 0;
    }

    @Override
    public UsuarioEntity travarPorId(Connection c, UUID id) {
        return jdbc.queryOneOn(c, QUERY_USUARIO_POR_ID_LOCK, new Object[]{id}, rs -> new UsuarioEntity(
                rs.getObject("id", UUID.class), rs.getString("usuario_sub"), rs.getString("nome"), rs.getString("email"),
                rs.getBoolean("sistema_admin"), rs.getObject("excluido_em") != null, rs.getString("foto_key")));
    }

    @Override
    public void excluir(Connection c, UsuarioEntity u) {
        jdbc.updateOn(c, QUERY_CLIENTE_DESLIGAR_USUARIO, new Object[]{u.email(), u.sub()});
        jdbc.updateOn(c, QUERY_AGENDAMENTO_DESLIGAR_USUARIO, new Object[]{u.sub()});
        jdbc.updateOn(c, QUERY_USUARIO_EXCLUIR, new Object[]{u.id()});
    }

    @Override
    public boolean liberar(UUID id) {
        return jdbc.update(QUERY_USUARIO_LIBERAR, new Object[]{id}) > 0;
    }
}
