package br.com.elife.service.impl;

import br.com.elife.dto.request.AtualizarSalaoRequest;
import br.com.elife.dto.request.CriarSalaoRequest;
import br.com.elife.dto.request.RegrasRequest;
import br.com.elife.dto.response.MeResponse;
import br.com.elife.dto.response.SalaoResponse;
import br.com.elife.dto.response.UsuarioResponse;
import br.com.elife.entity.MembroEntity;
import br.com.elife.entity.SalaoEntity;
import br.com.elife.exception.RegraNegocioException;
import br.com.elife.repository.MembroRepositoryInterface;
import br.com.elife.repository.SalaoRepositoryInterface;
import br.com.elife.repository.UsuarioRepositoryInterface;
import br.com.elife.repository.support.JdbcRunner;
import br.com.elife.service.AcessoService;
import br.com.elife.service.ContaServiceInterface;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.text.Normalizer;

@ApplicationScoped
@Slf4j
public class ContaService implements ContaServiceInterface {

    @jakarta.inject.Inject
    br.com.elife.storage.FotoStorage fotos;

    private final JdbcRunner jdbc;
    private final SalaoRepositoryInterface saloes;
    private final MembroRepositoryInterface membros;
    private final AcessoService acesso;
    private final UsuarioRepositoryInterface usuarios;

    @Inject
    public ContaService(JdbcRunner jdbc, SalaoRepositoryInterface saloes,
                        MembroRepositoryInterface membros, AcessoService acesso,
                        UsuarioRepositoryInterface usuarios) {
        this.jdbc = jdbc;
        this.saloes = saloes;
        this.membros = membros;
        this.acesso = acesso;
        this.usuarios = usuarios;
    }

    @Override
    public MeResponse me(String sub, String nome, String email) {
        UsuarioResponse usuario = new UsuarioResponse(sub, nome, email);
        UsuarioRepositoryInterface.Acesso conta = usuarios.registrarAcesso(sub, nome, email);
        String contaFoto = fotos.urlLeitura(conta.fotoKey());
        MembroEntity m = membros.buscarPorSub(sub);
        if (m == null) {
            return new MeResponse(usuario, null, null, null, null, null, null, conta.sistemaAdmin(), contaFoto);
        }
        SalaoEntity s = saloes.buscarPorId(m.getSalaoId());
        return new MeResponse(usuario, m.getPapel(), m.getId(), m.getAtende(), SalaoResponse.de(s, fotos::urlLeitura),
                fotos.urlLeitura(m.getFotoKey()), m.getBio(), conta.sistemaAdmin(), contaFoto);
    }

    @Override
    public MeResponse criarSalao(String sub, String nome, String email, CriarSalaoRequest r) {
        usuarios.registrarAcesso(sub, nome, email); // conta excluída não cria salão
        String slug = slugDisponivel(r.nome());
        jdbc.inTransaction(c -> {
            if (membros.buscarPorSub(c, sub) != null) {
                throw new RegraNegocioException("ja_tem_salao", "Sua conta já está vinculada a um salão.");
            }
            SalaoEntity salao = saloes.inserir(c, SalaoEntity.builder()
                    .nome(r.nome().trim()).slug(slug)
                    .publico(r.publico() == null ? "UNISSEX" : r.publico())
                    .telefone(r.telefone()).endereco(r.endereco()).cidade(r.cidade()).uf(r.uf())
                    .demo(false).build());
            membros.inserir(c, MembroEntity.builder()
                    .salaoId(salao.getId()).usuarioSub(sub).nome(nome).email(email)
                    .papel(MembroEntity.MASTER).atende(!Boolean.FALSE.equals(r.masterAtende())).build());
            log.info("[CONTA_SVC] Salão criado id={} slug={} master={}", salao.getId(), slug, sub);
            return salao;
        });
        return me(sub, nome, email);
    }

    @Override
    public SalaoResponse salaoAtual(String sub) {
        MembroEntity m = acesso.membroObrigatorio(sub);
        return SalaoResponse.de(saloes.buscarPorId(m.getSalaoId()), fotos::urlLeitura);
    }

    @Override
    public SalaoResponse atualizarSalao(String sub, AtualizarSalaoRequest r) {
        MembroEntity master = acesso.masterObrigatorio(sub);
        SalaoEntity atualizado = saloes.atualizar(SalaoEntity.builder()
                .id(master.getSalaoId()).nome(r.nome().trim()).publico(r.publico())
                .telefone(r.telefone()).endereco(r.endereco()).cidade(r.cidade()).uf(r.uf()).build());
        return SalaoResponse.de(atualizado, fotos::urlLeitura);
    }

    @Override
    public SalaoResponse atualizarRegras(String sub, RegrasRequest r) {
        MembroEntity master = acesso.masterObrigatorio(sub);
        return SalaoResponse.de(saloes.atualizarRegras(master.getSalaoId(), r.antecedenciaMinHoras(), r.antecedenciaMaxDias()),
                fotos::urlLeitura);
    }

    /** "Studio Bela Vista!" -> "studio-bela-vista", com sufixo -2, -3... se já existir. */
    String slugDisponivel(String nome) {
        String base = Normalizer.normalize(nome, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (base.isBlank()) base = "salao";
        if (base.equals("studio-demo")) base = "studio-demo-salao"; // reservado para o salão demo
        if (base.length() > 70) base = base.substring(0, 70);
        String slug = base;
        for (int i = 2; saloes.slugExiste(slug); i++) {
            slug = base + "-" + i;
        }
        return slug;
    }
}
