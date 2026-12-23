package br.com.elife.service;

import br.com.elife.dto.request.FotoUploadRequest;
import br.com.elife.dto.response.FotoResponse;
import br.com.elife.dto.response.FotoUploadResponse;
import br.com.elife.dto.response.MembroResponse;

import java.util.UUID;

public interface PerfilServiceInterface {
    FotoUploadResponse urlDeEnvio(String sub, FotoUploadRequest request);

    FotoResponse definirFotoMembro(String sub, UUID membroId, String key);

    void removerFotoMembro(String sub, UUID membroId);

    MembroResponse atualizarBio(String sub, UUID membroId, String bio);

    FotoResponse definirFotoCliente(String sub, UUID clienteId, String key);

    void removerFotoCliente(String sub, UUID clienteId);
}
