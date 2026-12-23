package br.com.elife.service.impl;

import br.com.elife.dto.request.ServicoRequest;
import br.com.elife.dto.response.ServicoResponse;
import br.com.elife.entity.MembroEntity;
import br.com.elife.entity.ServicoEntity;
import br.com.elife.exception.NaoEncontradoException;
import br.com.elife.exception.RegraNegocioException;
import br.com.elife.repository.ServicoRepositoryInterface;
import br.com.elife.repository.support.JdbcRunner;
import br.com.elife.service.AcessoService;
import br.com.elife.service.CatalogoServiceInterface;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.UUID;

/** Serviços de cada profissional (nome, duração, intervalo de limpeza, preço). */
@ApplicationScoped
@Slf4j
public class CatalogoService implements CatalogoServiceInterface {

    private final ServicoRepositoryInterface servicos;
    private final AcessoService acesso;

    @Inject
    public CatalogoService(ServicoRepositoryInterface servicos, AcessoService acesso) {
        this.servicos = servicos;
        this.acesso = acesso;
    }

    @Override
    public List<ServicoResponse> doMembro(String sub, UUID membroId) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        acesso.membroDoSalao(eu, membroId);
        return servicos.listarDoMembro(membroId).stream().map(ServicoResponse::de).toList();
    }

    @Override
    public List<ServicoResponse> doSalao(String sub) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        return servicos.listarDoSalao(eu.getSalaoId()).stream().map(ServicoResponse::de).toList();
    }

    @Override
    public ServicoResponse criar(String sub, UUID membroId, ServicoRequest r) {
        MembroEntity alvo = acesso.membroGerenciavel(sub, membroId);
        ServicoEntity s = preencher(ServicoEntity.builder().salaoId(alvo.getSalaoId()).membroId(alvo.getId()).build(), r);
        ServicoEntity criado = servicos.inserir(s);
        log.info("[CATALOGO_SVC] Serviço criado membro={} nome={}", membroId, criado.getNome());
        return ServicoResponse.de(criado);
    }

    @Override
    public ServicoResponse atualizar(String sub, UUID servicoId, ServicoRequest r) {
        ServicoEntity atual = doSalaoOuErro(sub, servicoId);
        acesso.membroGerenciavel(sub, atual.getMembroId());
        return ServicoResponse.de(servicos.atualizar(preencher(atual, r)));
    }

    @Override
    public void apagar(String sub, UUID servicoId) {
        ServicoEntity atual = doSalaoOuErro(sub, servicoId);
        acesso.membroGerenciavel(sub, atual.getMembroId());
        try {
            servicos.apagar(servicoId, atual.getSalaoId());
        } catch (RuntimeException e) {
            // FK de agendamento (Fase 3): serviço com histórico não some, só é desativado.
            throw new RegraNegocioException("servico_em_uso",
                    "Este serviço já tem agendamentos. Desative-o em vez de excluir.");
        }
    }

    private ServicoEntity doSalaoOuErro(String sub, UUID servicoId) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        ServicoEntity s = servicos.buscar(servicoId, eu.getSalaoId());
        if (s == null) {
            throw new NaoEncontradoException("Serviço não encontrado.");
        }
        return s;
    }

    private static ServicoEntity preencher(ServicoEntity s, ServicoRequest r) {
        s.setNome(r.nome().trim());
        s.setCategoria(r.categoria() == null ? "OUTRO" : r.categoria());
        s.setDescricao(r.descricao());
        s.setDuracaoMin(r.duracaoMin());
        s.setIntervaloMin(r.intervaloMin() == null ? 0 : r.intervaloMin());
        s.setPrecoCentavos(r.precoCentavos());
        s.setAtivo(!Boolean.FALSE.equals(r.ativo()));
        s.setRetornoDias(r.retornoDias());
        return s;
    }
}
