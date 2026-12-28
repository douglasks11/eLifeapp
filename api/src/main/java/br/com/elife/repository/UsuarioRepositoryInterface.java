package br.com.elife.repository;

import br.com.elife.entity.UsuarioEntity;

import java.sql.Connection;
import java.util.UUID;

/** Contas que já entraram no app (o login em si é do Casdoor). */
public interface UsuarioRepositoryInterface {
    record Acesso(UUID id, boolean sistemaAdmin, String fotoKey) {
    }

    /** Cria ou atualiza a conta de quem está entrando. Conta excluída é recusada. */
    Acesso registrarAcesso(String sub, String nome, String email);

    boolean sistemaAdmin(String sub);

    /** False se a conta foi excluída nesse meio-tempo. */
    boolean atualizarFoto(UUID id, String fotoKey);

    UsuarioEntity travarPorId(Connection c, UUID id);

    /** Apaga os dados e desliga a conta dos cadastros de cliente; o sub fica para barrar o mesmo login. */
    void excluir(Connection c, UsuarioEntity usuario);

    boolean liberar(UUID id);
}
