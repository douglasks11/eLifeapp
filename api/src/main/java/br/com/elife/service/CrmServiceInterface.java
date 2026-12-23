package br.com.elife.service;

import br.com.elife.dto.request.AtualizarClienteRequest;
import br.com.elife.dto.request.NotaRequest;
import br.com.elife.dto.response.ClienteResumoResponse;
import br.com.elife.dto.response.FichaClienteResponse;
import br.com.elife.dto.response.SegmentoResponse;

import java.util.List;
import java.util.UUID;

public interface CrmServiceInterface {
    List<ClienteResumoResponse> clientes(String sub);

    List<SegmentoResponse> segmentos(String sub);

    FichaClienteResponse ficha(String sub, UUID clienteId);

    FichaClienteResponse atualizar(String sub, UUID clienteId, AtualizarClienteRequest request);

    FichaClienteResponse novaNota(String sub, String autorNome, UUID clienteId, NotaRequest request);

    void apagarNota(String sub, UUID notaId);
}
