package br.com.elife.service;

import br.com.elife.dto.response.ClienteResponse;

import java.util.List;

public interface ClienteServiceInterface {
    List<ClienteResponse> listar(String sub);
}
