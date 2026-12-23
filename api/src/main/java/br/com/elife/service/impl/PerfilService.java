package br.com.elife.service.impl;

import br.com.elife.dto.request.FotoUploadRequest;
import br.com.elife.dto.response.FotoResponse;
import br.com.elife.dto.response.FotoUploadResponse;
import br.com.elife.dto.response.MembroResponse;
import br.com.elife.entity.ClienteEntity;
import br.com.elife.entity.MembroEntity;
import br.com.elife.exception.NaoEncontradoException;
import br.com.elife.repository.ClienteRepositoryInterface;
import br.com.elife.repository.MembroRepositoryInterface;
import br.com.elife.service.AcessoService;
import br.com.elife.service.PerfilServiceInterface;
import br.com.elife.storage.FotoStorage;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.util.UUID;

/**
 * Foto e apresentação do profissional; foto do cliente.
 * Profissional: o master edita qualquer um, o profissional só a si mesmo. Cliente: qualquer membro do salão.
 */
@ApplicationScoped
@Slf4j
public class PerfilService implements PerfilServiceInterface {

    private final AcessoService acesso;
    private final MembroRepositoryInterface membros;
    private final ClienteRepositoryInterface clientes;
    private final FotoStorage fotos;

    @Inject
    public PerfilService(AcessoService acesso, MembroRepositoryInterface membros, ClienteRepositoryInterface clientes, FotoStorage fotos) {
        this.acesso = acesso;
        this.membros = membros;
        this.clientes = clientes;
        this.fotos = fotos;
    }

    @Override
    public FotoUploadResponse urlDeEnvio(String sub, FotoUploadRequest r) {
        String prefixo = "MEMBRO".equals(r.alvo()) ? prefixoMembro(sub, r.id()) : prefixoCliente(sub, r.id());
        FotoStorage.Upload u = fotos.novoUpload(prefixo, r.contentType(), r.tamanhoBytes());
        return new FotoUploadResponse(u.key(), u.uploadUrl(), u.contentType(), u.expiraEm());
    }

    @Override
    public FotoResponse definirFotoMembro(String sub, UUID membroId, String key) {
        MembroEntity m = acesso.membroGerenciavel(sub, membroId);
        fotos.validarEnviada(key, FotoStorage.prefixoMembro(m.getSalaoId(), m.getId()));
        membros.atualizarFoto(m.getId(), key);
        if (m.getFotoKey() != null && !m.getFotoKey().equals(key)) fotos.apagar(m.getFotoKey());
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
    public FotoResponse definirFotoCliente(String sub, UUID clienteId, String key) {
        ClienteEntity c = clienteDoSalao(sub, clienteId);
        fotos.validarEnviada(key, FotoStorage.prefixoCliente(c.getSalaoId(), c.getId()));
        clientes.atualizarFoto(c.getId(), c.getSalaoId(), key);
        if (c.getFotoKey() != null && !c.getFotoKey().equals(key)) fotos.apagar(c.getFotoKey());
        log.info("[PERFIL_SVC] Foto do cliente {} atualizada por {}", clienteId, sub);
        return new FotoResponse(fotos.urlLeitura(key));
    }

    @Override
    public void removerFotoCliente(String sub, UUID clienteId) {
        ClienteEntity c = clienteDoSalao(sub, clienteId);
        clientes.atualizarFoto(c.getId(), c.getSalaoId(), null);
        fotos.apagar(c.getFotoKey());
    }

    private String prefixoMembro(String sub, UUID membroId) {
        MembroEntity m = acesso.membroGerenciavel(sub, membroId);
        return FotoStorage.prefixoMembro(m.getSalaoId(), m.getId());
    }

    private String prefixoCliente(String sub, UUID clienteId) {
        ClienteEntity c = clienteDoSalao(sub, clienteId);
        return FotoStorage.prefixoCliente(c.getSalaoId(), c.getId());
    }

    private ClienteEntity clienteDoSalao(String sub, UUID clienteId) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        ClienteEntity c = clientes.buscar(clienteId, eu.getSalaoId());
        if (c == null) throw new NaoEncontradoException("Cliente não encontrado.");
        return c;
    }
}
