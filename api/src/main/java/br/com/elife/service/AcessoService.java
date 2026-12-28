package br.com.elife.service;

import br.com.elife.entity.MembroEntity;
import br.com.elife.exception.NaoEncontradoException;
import br.com.elife.exception.ProibidoException;
import br.com.elife.repository.MembroRepositoryInterface;
import br.com.elife.repository.UsuarioRepositoryInterface;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.UUID;

/** Resolve o vínculo do usuário com o salão e aplica as checagens de papel. */
@ApplicationScoped
public class AcessoService {

    private final MembroRepositoryInterface membros;
    private final UsuarioRepositoryInterface usuarios;

    @Inject
    public AcessoService(MembroRepositoryInterface membros, UsuarioRepositoryInterface usuarios) {
        this.membros = membros;
        this.usuarios = usuarios;
    }

    /** Permissão SYSTEM_ADMIN: vale para o sistema inteiro e não depende do papel no salão. */
    public void sistemaAdminObrigatorio(String sub) {
        if (!usuarios.sistemaAdmin(sub)) {
            throw new ProibidoException("Só a administração do sistema pode fazer isso.");
        }
    }

    public MembroEntity membroObrigatorio(String sub) {
        MembroEntity m = membros.buscarPorSub(sub);
        if (m == null) {
            throw new ProibidoException("Você ainda não faz parte de um salão.");
        }
        return m;
    }

    public MembroEntity masterObrigatorio(String sub) {
        MembroEntity m = membroObrigatorio(sub);
        if (!m.isMaster()) {
            throw new ProibidoException("Só o master do salão pode fazer isso.");
        }
        return m;
    }

    /** Membro do mesmo salão de quem chama (qualquer papel pode ver). */
    public MembroEntity membroDoSalao(MembroEntity eu, UUID membroId) {
        MembroEntity alvo = membros.buscarPorIdNoSalao(membroId, eu.getSalaoId());
        if (alvo == null) {
            throw new NaoEncontradoException("Profissional não encontrado neste salão.");
        }
        return alvo;
    }

    /** Master gerencia qualquer membro; profissional só a si mesmo (serviços, jornada, bloqueios). */
    public MembroEntity membroGerenciavel(String sub, UUID membroId) {
        MembroEntity eu = membroObrigatorio(sub);
        MembroEntity alvo = membroDoSalao(eu, membroId);
        if (!eu.isMaster() && !alvo.getId().equals(eu.getId())) {
            throw new ProibidoException("Você só pode alterar a sua própria agenda e os seus serviços.");
        }
        return alvo;
    }
}
