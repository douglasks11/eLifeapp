package br.com.elife.service;

import br.com.elife.dto.response.FotoResponse;
import br.com.elife.dto.response.MembroResponse;

import java.util.UUID;

public interface PerfilServiceInterface {
    FotoResponse definirFotoMembro(String sub, UUID membroId, byte[] imagem);

    void removerFotoMembro(String sub, UUID membroId);

    MembroResponse atualizarBio(String sub, UUID membroId, String bio);

    /** Foto da pessoa como cliente, vista pelos salões onde ela agenda com a conta. */
    FotoResponse definirFotoConta(String sub, String nome, String email, byte[] imagem);

    void removerFotoConta(String sub, String nome, String email);
}
