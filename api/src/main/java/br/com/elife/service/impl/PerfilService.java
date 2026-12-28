package br.com.elife.service.impl;

import br.com.elife.dto.response.FotoResponse;
import br.com.elife.dto.response.MembroResponse;
import br.com.elife.entity.MembroEntity;
import br.com.elife.exception.RegraNegocioException;
import br.com.elife.repository.MembroRepositoryInterface;
import br.com.elife.repository.UsuarioRepositoryInterface;
import br.com.elife.service.AcessoService;
import br.com.elife.service.PerfilServiceInterface;
import br.com.elife.storage.FotoStorage;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.util.UUID;

/**
 * Foto e apresentação do profissional; foto da conta do cliente.
 * Profissional: o master edita qualquer um, o profissional só a si mesmo. Cliente: só a própria pessoa.
 */
@ApplicationScoped
@Slf4j
public class PerfilService implements PerfilServiceInterface {

    private final AcessoService acesso;
    private final MembroRepositoryInterface membros;
    private final UsuarioRepositoryInterface usuarios;
    private final FotoStorage fotos;

    @Inject
    public PerfilService(AcessoService acesso, MembroRepositoryInterface membros, UsuarioRepositoryInterface usuarios, FotoStorage fotos) {
        this.acesso = acesso;
        this.membros = membros;
        this.usuarios = usuarios;
        this.fotos = fotos;
    }

    @Override
    public FotoResponse definirFotoMembro(String sub, UUID membroId, byte[] imagem) {
        MembroEntity m = acesso.membroGerenciavel(sub, membroId);
        String key = fotos.guardar(FotoStorage.prefixoMembro(m.getSalaoId(), m.getId()), imagem);
        membros.atualizarFoto(m.getId(), key);
        fotos.apagar(m.getFotoKey());
        log.info("[PERFIL_SVC] Foto do membro {} atualizada por {}", membroId, sub);
        return new FotoResponse(fotos.urlLeitura(key));
    }

    @Override
    public void removerFotoMembro(String sub, UUID membroId) {
        MembroEntity m = acesso.membroGerenciavel(sub, membroId);
        membros.atualizarFoto(m.getId(), null);
        fotos.apagar(m.getFotoKey());
    }

    @Override
    public MembroResponse atualizarBio(String sub, UUID membroId, String bio) {
        MembroEntity m = acesso.membroGerenciavel(sub, membroId);
        String limpa = bio == null || bio.isBlank() ? null : bio.trim();
        membros.atualizarBio(m.getId(), limpa);
        m.setBio(limpa);
        return MembroResponse.de(m, sub, fotos.urlLeitura(m.getFotoKey()));
    }

    @Override
    public FotoResponse definirFotoConta(String sub, String nome, String email, byte[] imagem) {
        UsuarioRepositoryInterface.Acesso conta = usuarios.registrarAcesso(sub, nome, email); // conta excluída não envia
        String key = fotos.guardar(FotoStorage.prefixoCliente(conta.id()), imagem);
        if (!usuarios.atualizarFoto(conta.id(), key)) {
            fotos.apagar(key);
            throw new RegraNegocioException("conta_excluida", "Esta conta foi excluída do elifee.");
        }
        fotos.apagar(conta.fotoKey());
        log.info("[PERFIL_SVC] Foto da conta {} atualizada", conta.id());
        return new FotoResponse(fotos.urlLeitura(key));
    }

    @Override
    public void removerFotoConta(String sub, String nome, String email) {
        UsuarioRepositoryInterface.Acesso conta = usuarios.registrarAcesso(sub, nome, email);
        usuarios.atualizarFoto(conta.id(), null);
        fotos.apagar(conta.fotoKey());
    }
}
