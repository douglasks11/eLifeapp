package br.com.elife.repository;

import br.com.elife.dto.response.*;

import java.sql.Connection;
import java.util.List;
import java.util.UUID;

/** Consultas que enxergam todos os salões. Só o AdminService usa, depois de conferir a permissão SYSTEM_ADMIN. */
public interface AdminRepositoryInterface {
    AdminResumoResponse.Numeros numeros();

    List<AdminResumoResponse.Estado> estados();

    List<AdminResumoResponse.Mes> meses();

    AdminPaginaResponse<AdminSalaoResponse> saloes(String busca, String regiao, int pagina);

    AdminSalaoResponse salao(UUID id);

    AdminPaginaResponse<AdminClienteResponse> clientes(String busca, UUID salaoId, int pagina);

    AdminPaginaResponse<AdminContaResponse> contas(String busca, boolean excluidas, int pagina);

    boolean excluirSalao(Connection c, UUID id);

    boolean removerProfissional(Connection c, UUID membroId);
}
