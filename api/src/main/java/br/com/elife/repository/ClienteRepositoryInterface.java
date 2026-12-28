package br.com.elife.repository;

import br.com.elife.entity.ClienteEntity;

import java.sql.Connection;
import java.util.List;
import java.util.UUID;

public interface ClienteRepositoryInterface {
    List<ClienteEntity> listarDoSalao(UUID salaoId);

    ClienteEntity inserir(Connection c, ClienteEntity cliente);

    ClienteEntity inserir(ClienteEntity cliente);

    ClienteEntity buscar(UUID id, UUID salaoId);

    /** Compara só os dígitos do telefone. */
    /** Fichas do salão com esse telefone, da mais antiga para a mais nova. */
    List<ClienteEntity> listarPorTelefone(UUID salaoId, String telefone);

    ClienteEntity buscarPorUsuario(UUID salaoId, String usuarioSub);
    ClienteEntity atualizarFicha(ClienteEntity cliente);

    void marcarAceitaMensagens(UUID id);

    void atualizarFoto(UUID id, UUID salaoId, String fotoKey);
}
