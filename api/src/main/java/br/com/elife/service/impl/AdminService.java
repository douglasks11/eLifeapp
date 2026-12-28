package br.com.elife.service.impl;

import br.com.elife.agenda.AgendaCore;
import br.com.elife.dto.request.AdminSalaoRequest;
import br.com.elife.dto.response.*;
import br.com.elife.entity.MembroEntity;
import br.com.elife.entity.SalaoEntity;
import br.com.elife.entity.UsuarioEntity;
import br.com.elife.exception.NaoEncontradoException;
import br.com.elife.exception.RegraNegocioException;
import br.com.elife.repository.*;
import br.com.elife.repository.support.JdbcRunner;
import br.com.elife.service.AcessoService;
import br.com.elife.service.AdminServiceInterface;
import br.com.elife.storage.FotoStorage;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.util.UUID;

@ApplicationScoped
@Slf4j
public class AdminService implements AdminServiceInterface {

    private final AcessoService acesso;
    private final AdminRepositoryInterface admin;
    private final UsuarioRepositoryInterface usuarios;
    private final SalaoRepositoryInterface saloes;
    private final MembroRepositoryInterface membros;
    private final AgendamentoRepositoryInterface agendamentos;
    private final FotoStorage fotos;
    private final JdbcRunner jdbc;

    @Inject
    public AdminService(AcessoService acesso, AdminRepositoryInterface admin, UsuarioRepositoryInterface usuarios,
                        SalaoRepositoryInterface saloes, MembroRepositoryInterface membros,
                        AgendamentoRepositoryInterface agendamentos, FotoStorage fotos, JdbcRunner jdbc) {
        this.acesso = acesso;
        this.admin = admin;
        this.usuarios = usuarios;
        this.saloes = saloes;
        this.membros = membros;
        this.agendamentos = agendamentos;
        this.fotos = fotos;
        this.jdbc = jdbc;
    }

    @Override
    public AdminResumoResponse resumo(String sub) {
        acesso.sistemaAdminObrigatorio(sub);
        return new AdminResumoResponse(admin.numeros(), admin.estados(), admin.meses(), fotos.problema());
    }

    @Override
    public AdminPaginaResponse<AdminSalaoResponse> saloes(String sub, String busca, String regiao, int pagina) {
        acesso.sistemaAdminObrigatorio(sub);
        return admin.saloes(limpa(busca), regiao == null ? "" : regiao, Math.max(0, pagina));
    }

    @Override
    public AdminSalaoResponse salao(String sub, UUID id) {
        acesso.sistemaAdminObrigatorio(sub);
        AdminSalaoResponse s = admin.salao(id);
        if (s == null) throw new NaoEncontradoException("Salão não encontrado.");
        return s;
    }

    @Override
    public AdminSalaoResponse atualizarSalao(String sub, UUID id, AdminSalaoRequest r) {
        acesso.sistemaAdminObrigatorio(sub);
        SalaoEntity s = salaoOuErro(id);
        String antes = s.getNome();
        s.setNome(r.nome().trim());
        s.setTelefone(r.telefone());
        s.setCidade(r.cidade());
        s.setUf(r.uf());
        saloes.atualizar(s);
        log.info("[ADMIN_SVC] Salão {} alterado por {} (nome: '{}' -> '{}')", id, sub, antes, s.getNome());
        return admin.salao(id);
    }

    @Override
    public void excluirSalao(String sub, UUID id, String confirmacao) {
        acesso.sistemaAdminObrigatorio(sub);
        SalaoEntity s = salaoOuErro(id);
        if (confirmacao == null || !confirmacao.trim().equalsIgnoreCase(s.getNome().trim())) {
            throw new RegraNegocioException("confirmacao", "Digite o nome do salão exatamente como ele aparece para excluir.");
        }
        jdbc.inTransaction(c -> admin.excluirSalao(c, id));
        fotos.apagarPrefixo(FotoStorage.prefixoSalao(id));
        log.warn("[ADMIN_SVC] Salão {} ('{}') excluído por {}", id, s.getNome(), sub);
    }

    @Override
    public AdminPaginaResponse<AdminClienteResponse> clientes(String sub, String busca, UUID salaoId, int pagina) {
        acesso.sistemaAdminObrigatorio(sub);
        return admin.clientes(limpa(busca), salaoId, Math.max(0, pagina));
    }

    @Override
    public AdminPaginaResponse<AdminContaResponse> contas(String sub, String busca, boolean excluidas, int pagina) {
        acesso.sistemaAdminObrigatorio(sub);
        return admin.contas(limpa(busca), excluidas, Math.max(0, pagina));
    }

    @Override
    public void excluirConta(String sub, UUID id) {
        acesso.sistemaAdminObrigatorio(sub);
        java.util.List<String> apagar = jdbc.inTransaction(c -> {
            UsuarioEntity u = usuarios.travarPorId(c, id);
            if (u == null || u.excluido()) throw new NaoEncontradoException("Conta não encontrada.");
            if (u.sistemaAdmin()) {
                throw new RegraNegocioException("conta_admin", "Contas SYSTEM_ADMIN não podem ser excluídas por aqui. Tire a permissão antes.");
            }
            MembroEntity m = membros.buscarPorSub(c, u.sub());
            if (m != null) sairDaEquipe(c, m);
            usuarios.excluir(c, u);
            return java.util.Arrays.asList(u.fotoKey(), m == null ? null : m.getFotoKey());
        });
        apagar.forEach(fotos::apagar);
        log.warn("[ADMIN_SVC] Conta {} excluída por {}", id, sub);
    }

    private void sairDaEquipe(java.sql.Connection c, MembroEntity m) {
        SalaoEntity s = saloes.buscarPorId(m.getSalaoId());
        if (m.isMaster()) {
            throw new RegraNegocioException("conta_master", "Esta pessoa é dona do salão \"" + s.getNome() + "\". Exclua o salão antes.");
        }
        long futuros = agendamentos.futurosDoMembro(m.getId(), AgendaCore.agora(s));
        if (futuros > 0) {
            throw new RegraNegocioException("profissional_com_agenda", "Esta pessoa tem " + futuros
                    + " agendamento(s) futuros no salão \"" + s.getNome() + "\". O salão precisa cancelar ou remarcar antes.");
        }
        admin.removerProfissional(c, m.getId());
    }

    @Override
    public void liberarConta(String sub, UUID id) {
        acesso.sistemaAdminObrigatorio(sub);
        if (!usuarios.liberar(id)) throw new NaoEncontradoException("Conta excluída não encontrada.");
        log.warn("[ADMIN_SVC] Conta {} liberada por {}", id, sub);
    }

    private SalaoEntity salaoOuErro(UUID id) {
        SalaoEntity s = saloes.buscarPorId(id);
        if (s == null) throw new NaoEncontradoException("Salão não encontrado.");
        return s;
    }

    private static String limpa(String busca) {
        return busca == null ? "" : busca.trim();
    }
}
