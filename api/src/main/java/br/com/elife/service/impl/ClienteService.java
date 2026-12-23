package br.com.elife.service.impl;

import br.com.elife.dto.response.ClienteResponse;
import br.com.elife.entity.MembroEntity;
import br.com.elife.repository.ClienteRepositoryInterface;
import br.com.elife.service.AcessoService;
import br.com.elife.service.ClienteServiceInterface;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.List;

@ApplicationScoped
public class ClienteService implements ClienteServiceInterface {

    private final ClienteRepositoryInterface clientes;
    private final AcessoService acesso;

    @Inject
    public ClienteService(ClienteRepositoryInterface clientes, AcessoService acesso) {
        this.clientes = clientes;
        this.acesso = acesso;
    }

    @Override
    public List<ClienteResponse> listar(String sub) {
        MembroEntity m = acesso.membroObrigatorio(sub);
        return clientes.listarDoSalao(m.getSalaoId()).stream().map(ClienteResponse::de).toList();
    }
}
