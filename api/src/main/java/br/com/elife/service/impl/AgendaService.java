package br.com.elife.service.impl;

import br.com.elife.agenda.AgendaCore;
import br.com.elife.dto.request.AgendamentoRequest;
import br.com.elife.dto.request.ClienteRequest;
import br.com.elife.dto.request.RemarcarRequest;
import br.com.elife.dto.response.*;
import br.com.elife.dto.response.AgendaResponse.FaixaMembro;
import br.com.elife.entity.*;
import br.com.elife.exception.NaoEncontradoException;
import br.com.elife.exception.ProibidoException;
import br.com.elife.exception.RegraNegocioException;
import br.com.elife.repository.*;
import br.com.elife.repository.AgendamentoRepositoryInterface.HorarioOcupadoException;
import br.com.elife.service.AcessoService;
import br.com.elife.service.AgendaServiceInterface;
import br.com.elife.service.PromocaoServiceInterface;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Agenda do painel: master vê e mexe em todos; profissional só na própria coluna. */
@ApplicationScoped
@Slf4j
public class AgendaService implements AgendaServiceInterface {

    @jakarta.inject.Inject
    br.com.elife.storage.FotoStorage fotos;

    private final AcessoService acesso;
    private final AgendaCore core;
    private final SalaoRepositoryInterface saloes;
    private final MembroRepositoryInterface membros;
    private final ServicoRepositoryInterface servicos;
    private final ClienteRepositoryInterface clientes;
    private final JornadaRepositoryInterface jornadas;
    private final BloqueioRepositoryInterface bloqueios;
    private final AgendamentoRepositoryInterface agendamentos;
    private final PromocaoServiceInterface promocoes;

    @Inject
    public AgendaService(AcessoService acesso, AgendaCore core, SalaoRepositoryInterface saloes,
                         MembroRepositoryInterface membros, ServicoRepositoryInterface servicos,
                         ClienteRepositoryInterface clientes, JornadaRepositoryInterface jornadas,
                         BloqueioRepositoryInterface bloqueios, AgendamentoRepositoryInterface agendamentos,
                         PromocaoServiceInterface promocoes) {
        this.acesso = acesso;
        this.core = core;
        this.saloes = saloes;
        this.membros = membros;
        this.servicos = servicos;
        this.clientes = clientes;
        this.jornadas = jornadas;
        this.bloqueios = bloqueios;
        this.agendamentos = agendamentos;
        this.promocoes = promocoes;
    }

    @Override
    public AgendaResponse agenda(String sub, LocalDate de, int dias) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        int n = Math.max(1, Math.min(dias, 31));
        LocalDate ate = de.plusDays(n);
        LocalDateTime ini = de.atStartOfDay();
        LocalDateTime fim = ate.atStartOfDay();

        List<MembroEntity> visiveis = membros.listarDoSalao(eu.getSalaoId()).stream()
                .filter(m -> Boolean.TRUE.equals(m.getAtende()))
                .filter(m -> eu.isMaster() || m.getId().equals(eu.getId()))
                .toList();
        List<UUID> ids = visiveis.stream().map(MembroEntity::getId).toList();

        return new AgendaResponse(de, ate,
                visiveis.stream().map(m -> MembroResponse.de(m, sub, fotos.urlLeitura(m.getFotoKey()))).toList(),
                jornadas.listarDoSalao(eu.getSalaoId()).stream()
                        .filter(j -> ids.contains(j.getMembroId()))
                        .map(j -> new FaixaMembro(j.getMembroId(), j.getDiaSemana(), j.getInicio(), j.getFim()))
                        .toList(),
                bloqueios.listarDoSalao(eu.getSalaoId(), ini, fim).stream()
                        .filter(b -> ids.contains(b.getMembroId()))
                        .map(BloqueioResponse::de).toList(),
                agendamentos.janelaDoSalao(eu.getSalaoId(), ini, fim).stream()
                        .filter(a -> ids.contains(a.getMembroId()))
                        .map(AgendamentoResponse::de).toList());
    }

    @Override
    public DisponibilidadeResponse disponibilidade(String sub, UUID membroId, UUID servicoId, LocalDate data) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        acesso.membroDoSalao(eu, membroId);
        ServicoEntity servico = servicoDoMembro(eu.getSalaoId(), servicoId, membroId);
        SalaoEntity salao = saloes.buscarPorId(eu.getSalaoId());
        // No painel a equipe agenda a partir de agora, sem a antecedência mínima do link público.
        List<String> horarios = core.horariosLivres(membroId, servico, data, AgendaCore.agora(salao)).stream()
                .map(t -> t.toString()).toList();
        return new DisponibilidadeResponse(data, membroId, servicoId, horarios);
    }

    @Override
    public AgendamentoResponse criar(String sub, AgendamentoRequest r) {
        MembroEntity alvo = acesso.membroGerenciavel(sub, r.membroId());
        ServicoEntity servico = servicoDoMembro(alvo.getSalaoId(), r.servicoId(), alvo.getId());
        if (!Boolean.TRUE.equals(servico.getAtivo())) {
            throw new RegraNegocioException("servico_inativo", "Esse serviço está desativado.");
        }
        boolean encaixe = Boolean.TRUE.equals(r.encaixe());
        core.validarHorario(alvo.getId(), alvo.getNome(), servico.getDuracaoMin(), servico.getIntervaloMin(), r.inicio(), encaixe);
        // Cupom conferido antes do cadastro rápido: cliente novo conta como primeira visita.
        PromocaoServiceInterface.Aplicacao cupom = r.cupom() == null || r.cupom().isBlank() ? null
                : promocoes.aplicar(saloes.buscarPorId(alvo.getSalaoId()), r.cupom(), servico, r.inicio(), r.clienteId(),
                        r.clienteId() == null ? List.of() : List.of(r.clienteId()));
        ClienteEntity cliente = resolverCliente(alvo.getSalaoId(), r);

        UUID id = core.gravar(AgendamentoEntity.builder()
                .salaoId(alvo.getSalaoId()).membroId(alvo.getId()).clienteId(cliente.getId())
                .servicoId(servico.getId()).servicoNome(servico.getNome())
                .duracaoMin(servico.getDuracaoMin()).precoCentavos(servico.getPrecoCentavos())
                .inicio(r.inicio()).fim(r.inicio().plusMinutes(servico.getDuracaoMin()))
                .fimOcupado(r.inicio().plusMinutes(servico.getDuracaoMin() + servico.getIntervaloMin()))
                .origem("PAINEL").encaixe(encaixe).observacoes(r.observacoes()).criadoPorSub(sub)
                .precoCentavos(cupom == null ? servico.getPrecoCentavos() : cupom.precoFinal())
                .cupomId(cupom == null ? null : cupom.cupomId()).descontoCentavos(cupom == null ? 0 : cupom.desconto())
                .build());
        log.info("[AGENDA_SVC] Agendamento criado id={} membro={} inicio={} encaixe={}", id, alvo.getId(), r.inicio(), encaixe);
        return AgendamentoResponse.de(agendamentos.buscar(id, alvo.getSalaoId()));
    }

    @Override
    public AgendamentoResponse remarcar(String sub, UUID id, RemarcarRequest r) {
        AgendamentoEntity a = doUsuarioOuErro(sub, id);
        if (!a.isAtivo()) {
            throw new RegraNegocioException("agendamento_encerrado", "Só dá para remarcar agendamentos ativos.");
        }
        MembroEntity destino = r.membroId() == null || r.membroId().equals(a.getMembroId())
                ? acesso.membroGerenciavel(sub, a.getMembroId())
                : acesso.membroGerenciavel(sub, r.membroId());
        int intervalo = a.getFimOcupado().compareTo(a.getFim()) == 0 ? 0
                : (int) java.time.Duration.between(a.getFim(), a.getFimOcupado()).toMinutes();
        boolean encaixe = Boolean.TRUE.equals(r.encaixe());
        core.validarHorario(destino.getId(), destino.getNome(), a.getDuracaoMin(), intervalo, r.inicio(), encaixe);

        a.setMembroId(destino.getId());
        a.setInicio(r.inicio());
        a.setFim(r.inicio().plusMinutes(a.getDuracaoMin()));
        a.setFimOcupado(r.inicio().plusMinutes(a.getDuracaoMin() + intervalo));
        a.setEncaixe(encaixe);
        try {
            agendamentos.atualizarHorario(a);
        } catch (HorarioOcupadoException e) {
            throw AgendaCore.ocupado();
        }
        return AgendamentoResponse.de(agendamentos.buscar(id, a.getSalaoId()));
    }

    @Override
    public AgendamentoResponse mudarStatus(String sub, UUID id, String status) {
        AgendamentoEntity a = doUsuarioOuErro(sub, id);
        try {
            agendamentos.atualizarStatus(id, a.getSalaoId(), status);
        } catch (HorarioOcupadoException e) {
            throw new RegraNegocioException("horario_ocupado",
                    "Não dá para reabrir: o horário já foi ocupado por outro agendamento.");
        }
        log.info("[AGENDA_SVC] Status id={} {} -> {}", id, a.getStatus(), status);
        if ("CONCLUIDO".equals(status)) promocoes.verificarPremio(a.getSalaoId(), a.getClienteId());
        return AgendamentoResponse.de(agendamentos.buscar(id, a.getSalaoId()));
    }

    @Override
    public ClienteResponse cadastrarCliente(String sub, ClienteRequest r) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        return ClienteResponse.de(clientes.inserir(ClienteEntity.builder()
                .salaoId(eu.getSalaoId()).nome(r.nome().trim()).telefone(r.telefone())
                .email(r.email()).observacoes(r.observacoes()).build()));
    }

    private AgendamentoEntity doUsuarioOuErro(String sub, UUID id) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        AgendamentoEntity a = agendamentos.buscar(id, eu.getSalaoId());
        if (a == null) {
            throw new NaoEncontradoException("Agendamento não encontrado.");
        }
        if (!eu.isMaster() && !a.getMembroId().equals(eu.getId())) {
            throw new ProibidoException("Esse agendamento é de outro profissional.");
        }
        return a;
    }

    private ServicoEntity servicoDoMembro(UUID salaoId, UUID servicoId, UUID membroId) {
        ServicoEntity s = servicos.buscar(servicoId, salaoId);
        if (s == null || !s.getMembroId().equals(membroId)) {
            throw new NaoEncontradoException("Serviço não encontrado para esse profissional.");
        }
        return s;
    }

    private ClienteEntity resolverCliente(UUID salaoId, AgendamentoRequest r) {
        if (r.clienteId() != null) {
            ClienteEntity c = clientes.buscar(r.clienteId(), salaoId);
            if (c == null) throw new NaoEncontradoException("Cliente não encontrado.");
            return c;
        }
        if (r.novoCliente() == null) {
            throw new RegraNegocioException("cliente_obrigatorio", "Escolha um cliente ou cadastre um novo.");
        }
        List<ClienteEntity> existentes = clientes.listarPorTelefone(salaoId, r.novoCliente().telefone());
        if (!existentes.isEmpty()) return existentes.get(0);
        ClienteRequest n = r.novoCliente();
        return clientes.inserir(ClienteEntity.builder().salaoId(salaoId).nome(n.nome().trim())
                .telefone(n.telefone()).email(n.email()).observacoes(n.observacoes()).build());
    }
}
