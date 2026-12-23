package br.com.elife.service;

import br.com.elife.dto.request.ServicoRequest;
import br.com.elife.dto.response.ServicoResponse;

import java.util.List;
import java.util.UUID;

public interface CatalogoServiceInterface {
    List<ServicoResponse> doMembro(String sub, UUID membroId);

    List<ServicoResponse> doSalao(String sub);

    ServicoResponse criar(String sub, UUID membroId, ServicoRequest request);

    ServicoResponse atualizar(String sub, UUID servicoId, ServicoRequest request);

    void apagar(String sub, UUID servicoId);
}
