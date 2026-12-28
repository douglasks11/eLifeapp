package br.com.elife.service;

import br.com.elife.dto.response.FotoResponse;
import br.com.elife.dto.response.MembroResponse;

import java.util.UUID;

public interface PerfilServiceInterface {
    FotoResponse definirFotoMembro(String sub, UUID membroId, byte[] imagem);

    void removerFotoMembro(String sub, UUID membroId);

    MembroResponse atualizarBio(String sub, UUID membroId, String bio);

    FotoResponse definirFotoCliente(String sub, UUID clienteId, byte[] imagem);

    void removerFotoCliente(String sub, UUID clienteId);
}
