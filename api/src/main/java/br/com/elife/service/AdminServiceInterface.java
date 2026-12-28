package br.com.elife.service;

import br.com.elife.dto.request.AdminSalaoRequest;
import br.com.elife.dto.response.*;

import java.util.UUID;

/** Administração do sistema. Todo método confere a permissão SYSTEM_ADMIN de quem chama. */
public interface AdminServiceInterface {
    AdminResumoResponse resumo(String sub);

    AdminPaginaResponse<AdminSalaoResponse> saloes(String sub, String busca, String regiao, int pagina);

    AdminSalaoResponse salao(String sub, UUID id);

    AdminSalaoResponse atualizarSalao(String sub, UUID id, AdminSalaoRequest request);

    void excluirSalao(String sub, UUID id, String confirmacao);

    AdminPaginaResponse<AdminClienteResponse> clientes(String sub, String busca, UUID salaoId, int pagina);

    AdminPaginaResponse<AdminContaResponse> contas(String sub, String busca, boolean excluidas, int pagina);

    void excluirConta(String sub, UUID id);

    void liberarConta(String sub, UUID id);
}
