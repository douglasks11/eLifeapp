package br.com.elife.service.impl;

import br.com.elife.agenda.AgendaCore;
import br.com.elife.dto.request.AgendamentoPublicoRequest;
import br.com.elife.dto.response.*;
import br.com.elife.entity.*;
import br.com.elife.exception.NaoEncontradoException;
import br.com.elife.exception.RegraNegocioException;
import br.com.elife.repository.*;
import br.com.elife.dto.request.ValidarCupomRequest;
import br.com.elife.service.PromocaoServiceInterface;
import br.com.elife.service.PublicoServiceInterface;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Link público do salão (/s/{slug}): o cliente escolhe profissional, serviço, dia e horário.
 * Aqui valem as regras de antecedência do salão e não existe encaixe.
 */
@ApplicationScoped
@Slf4j
public class PublicoService implements PublicoServiceInterface {

    @jakarta.inject.Inject
    br.com.elife.storage.FotoStorage fotos;

    private final AgendaCore core;
    private final SalaoRepositoryInterface saloes;
    private final MembroRepositoryInterface membros;
    private final ServicoRepositoryInterface servicos;
    private final ClienteRepositoryInterface clientes;
    private final AgendamentoRepositoryInterface agendamentos;
    private final PromocaoServiceInterface promocoes;
    private final PromocaoRepositoryInterface promocaoRepo;

    @Inject
    public PublicoService(AgendaCore core, SalaoRepositoryInterface saloes, MembroRepositoryInterface membros,
                          ServicoRepositoryInterface servicos, ClienteRepositoryInterface clientes,
                          AgendamentoRepositoryInterface agendamentos, PromocaoServiceInterface promocoes,
                          PromocaoRepositoryInterface promocaoRepo) {
        this.core = core;
        this.saloes = saloes;
        this.membros = membros;
        this.servicos = servicos;
        this.clientes = clientes;
        this.agendamentos = agendamentos;
        this.promocoes = promocoes;
        this.promocaoRepo = promocaoRepo;
    }

    @Override
    public SalaoPublicoResponse salao(String slug) {
        SalaoEntity s = salaoOuErro(slug);
        List<ServicoEntity> todos = servicos.listarDoSalao(s.getId()).stream()
                .filter(sv -> Boolean.TRUE.equals(sv.getAtivo())).toList();
        List<SalaoPublicoResponse.Profissional> profissionais = membros.listarDoSalao(s.getId()).stream()
                .filter(m -> Boolean.TRUE.equals(m.getAtende()))
                .map(m -> new SalaoPublicoResponse.Profissional(m.getId(), m.getNome(), fotos.urlLeitura(m.getFotoKey()), m.getBio(), todos.stream()
                        .filter(sv -> sv.getMembroId().equals(m.getId()))
                        .map(sv -> new SalaoPublicoResponse.Servico(sv.getId(), sv.getNome(), sv.getCategoria(),
                                sv.getDescricao(), sv.getDuracaoMin(), sv.getPrecoCentavos()))
                        .toList()))
                .filter(p -> !p.servicos().isEmpty())
                .toList();
        return new SalaoPublicoResponse(s.getNome(), s.getSlug(), s.getPublico(), s.getTelefone(), s.getEndereco(),
                s.getCidade(), s.getUf(), s.getAntecedenciaMinHoras(), s.getAntecedenciaMaxDias(), profissionais,
                fidelidadePublica(s.getId()), fotos.urlLeitura(s.getCapaKey()), s.getFundo(),
                SalaoEntity.FUNDO_FOTO.equals(s.getFundo()) ? fotos.urlLeitura(s.getFundoKey()) : null);
    }

    @Override
    public List<DiaDisponivelResponse> dias(String slug, UUID servicoId, LocalDate de, int quantos) {
        SalaoEntity s = salaoOuErro(slug);
        ServicoEntity sv = servicoPublico(s, servicoId);
        LocalDateTime agora = AgendaCore.agora(s);
        LocalDate primeiro = de == null || de.isBefore(agora.toLocalDate()) ? agora.toLocalDate() : de;
        LocalDate ultimo = ultimoDia(s, agora);
        List<DiaDisponivelResponse> out = new ArrayList<>();
        for (LocalDate d = primeiro; !d.isAfter(ultimo) && out.size() < Math.min(quantos, 31); d = d.plusDays(1)) {
            out.add(new DiaDisponivelResponse(d, core.horariosLivres(sv.getMembroId(), sv, d, inicioMinimo(s, agora)).size()));
        }
        return out;
    }

    @Override
    public DisponibilidadeResponse horarios(String slug, UUID servicoId, LocalDate data) {
        SalaoEntity s = salaoOuErro(slug);
        ServicoEntity sv = servicoPublico(s, servicoId);
        LocalDateTime agora = AgendaCore.agora(s);
        List<String> livres = data.isAfter(ultimoDia(s, agora)) ? List.of()
                : core.horariosLivres(sv.getMembroId(), sv, data, inicioMinimo(s, agora)).stream().map(LocalTime::toString).toList();
        return new DisponibilidadeResponse(data, sv.getMembroId(), sv.getId(), livres);
    }

    @Override
    public AgendamentoPublicoResponse agendar(String slug, AgendamentoPublicoRequest r, String usuarioSub, String email) {
        SalaoEntity s = salaoOuErro(slug);
        ServicoEntity sv = servicoPublico(s, r.servicoId());
        LocalDateTime agora = AgendaCore.agora(s);
        LocalDateTime inicio = r.inicio().withSecond(0).withNano(0);
        // Só aceita exatamente um horário que o próprio link ofereceria.
        boolean livre = !inicio.toLocalDate().isAfter(ultimoDia(s, agora))
                && core.horariosLivres(sv.getMembroId(), sv, inicio.toLocalDate(), inicioMinimo(s, agora))
                .contains(inicio.toLocalTime());
        if (!livre) {
            throw new RegraNegocioException("horario_indisponivel",
                    "Esse horário acabou de ficar indisponível. Escolha outro, por favor.");
        }
        // O cupom é conferido antes de cadastrar o cliente: um cupom inválido não deixa cadastro pela metade.
        Fichas fichas = fichas(s.getId(), r.telefone(), usuarioSub);
        PromocaoServiceInterface.Aplicacao cupom = temCupom(r.cupom())
                ? promocoes.aplicar(s, r.cupom(), sv, inicio, fichas.dono(), fichas.ids()) : null;
        ClienteEntity cliente = resolverCliente(s.getId(), r, fichas, usuarioSub, email);
        UUID id = core.gravar(AgendamentoEntity.builder()
                .salaoId(s.getId()).membroId(sv.getMembroId()).clienteId(cliente.getId())
                .servicoId(sv.getId()).servicoNome(sv.getNome())
                .duracaoMin(sv.getDuracaoMin()).precoCentavos(sv.getPrecoCentavos())
                .inicio(inicio).fim(inicio.plusMinutes(sv.getDuracaoMin()))
                .fimOcupado(inicio.plusMinutes(sv.getDuracaoMin() + sv.getIntervaloMin()))
                .origem("LINK").encaixe(false).observacoes(r.observacoes()).criadoPorSub(usuarioSub)
                .precoCentavos(cupom == null ? sv.getPrecoCentavos() : cupom.precoFinal())
                .cupomId(cupom == null ? null : cupom.cupomId()).descontoCentavos(cupom == null ? 0 : cupom.desconto())
                .build());
        log.info("[PUBLICO_SVC] Agendamento pelo link salao={} id={} inicio={} cupom={}", s.getSlug(), id, inicio,
                cupom == null ? "-" : cupom.codigo());
        return respostaComCartao(agendamentos.buscar(id, s.getId()), s, usuarioSub);
    }

    @Override
    public AgendamentoPublicoResponse verPorToken(String token, String usuarioSub) {
        AgendamentoEntity a = porTokenOuErro(token);
        return respostaComCartao(a, saloes.buscarPorId(a.getSalaoId()), usuarioSub);
    }

    @Override
    public AgendamentoPublicoResponse cancelarPorToken(String token) {
        AgendamentoEntity a = porTokenOuErro(token);
        SalaoEntity s = saloes.buscarPorId(a.getSalaoId());
        if (!a.isAtivo()) {
            throw new RegraNegocioException("agendamento_encerrado", "Esse agendamento não está mais ativo.");
        }
        if (AgendaCore.agora(s).isAfter(limiteCancelamento(a, s))) {
            throw new RegraNegocioException("fora_do_prazo",
                    "O cancelamento pelo link vai até " + s.getAntecedenciaMinHoras()
                            + "h antes do horário. Fale com o salão pelo WhatsApp.");
        }
        agendamentos.atualizarStatus(a.getId(), s.getId(), "CANCELADO");
        log.info("[PUBLICO_SVC] Cancelado pelo cliente id={}", a.getId());
        return resposta(agendamentos.buscar(a.getId(), s.getId()), s);
    }

    @Override
    public List<AgendamentoPublicoResponse> doUsuario(String usuarioSub) {
        return agendamentos.doUsuario(usuarioSub).stream()
                .map(a -> resposta(a, saloes.buscarPorId(a.getSalaoId()))).toList();
    }

    private ClienteEntity resolverCliente(UUID salaoId, AgendamentoPublicoRequest r, Fichas fichas, String usuarioSub, String email) {
        boolean aceita = Boolean.TRUE.equals(r.aceitaMensagens());
        ClienteEntity c = fichas.usar();
        if (c == null) {
            return clientes.inserir(ClienteEntity.builder().salaoId(salaoId).nome(r.nome().trim())
                    .telefone(r.telefone().trim()).email(email).usuarioSub(usuarioSub).aceitaMensagens(aceita).build());
        }
        // Só liga a autorização; desmarcar não revoga aqui (isso é feito na ficha, a pedido do cliente).
        if (aceita && !Boolean.TRUE.equals(c.getAceitaMensagens())) clientes.marcarAceitaMensagens(c.getId());
        return c;
    }

    private AgendamentoPublicoResponse resposta(AgendamentoEntity a, SalaoEntity s) {
        LocalDateTime limite = limiteCancelamento(a, s);
        boolean podeCancelar = a.isAtivo() && !AgendaCore.agora(s).isAfter(limite);
        return new AgendamentoPublicoResponse(a.getTokenCliente(), s.getNome(), s.getSlug(), s.getTelefone(),
                a.getServicoNome(), a.getMembroNome(), a.getPrecoCentavos(), a.getInicio(), a.getFim(), a.getStatus(),
                podeCancelar, limite, a.getServicoId(), a.getMembroId(),
                a.getDescontoCentavos() == null ? 0 : a.getDescontoCentavos(), a.getCupomCodigo(), null);
    }

    /** O cartão traz os códigos dos prêmios: só aparece para a conta ligada à ficha. */
    private AgendamentoPublicoResponse respostaComCartao(AgendamentoEntity a, SalaoEntity s, String usuarioSub) {
        AgendamentoPublicoResponse r = resposta(a, s);
        ClienteEntity minha = usuarioSub == null ? null : clientes.buscarPorUsuario(s.getId(), usuarioSub);
        if (minha == null || !minha.getId().equals(a.getClienteId())) return r;
        FidelidadeClienteResponse cartao = promocoes.cartao(s.getId(), a.getClienteId());
        return cartao == null ? r : new AgendamentoPublicoResponse(r.token(), r.salaoNome(), r.salaoSlug(), r.salaoTelefone(),
                r.servicoNome(), r.profissionalNome(), r.precoCentavos(), r.inicio(), r.fim(), r.status(), r.podeCancelar(),
                r.cancelavelAte(), r.servicoId(), r.membroId(), r.descontoCentavos(), r.cupomCodigo(), cartao);
    }

    @Override
    public CupomAplicadoResponse validarCupom(String slug, ValidarCupomRequest r, String usuarioSub) {
        SalaoEntity s = salaoOuErro(slug);
        ServicoEntity sv = servicoPublico(s, r.servicoId());
        Fichas fichas = fichas(s.getId(), r.telefone(), usuarioSub);
        return promocoes.aplicar(s, r.codigo(), sv, r.inicio(), fichas.dono(), fichas.ids()).resposta();
    }

    /**
     * Fichas de quem está agendando. O telefone digitado não prova quem é a pessoa, então ele nunca leva
     * à ficha ligada à conta de outro.
     *
     * @param dono ficha ligada à conta logada: a única que pode gastar prêmio e ver o cartão (null se não houver)
     * @param usar ficha que recebe o agendamento (null = cadastrar uma nova)
     * @param ids  todas as fichas da pessoa ou do telefone, para os limites de uso dos cupons
     */
    private record Fichas(UUID dono, ClienteEntity usar, Set<UUID> ids) {
    }

    private Fichas fichas(UUID salaoId, String telefone, String usuarioSub) {
        ClienteEntity minha = usuarioSub == null ? null : clientes.buscarPorUsuario(salaoId, usuarioSub);
        List<ClienteEntity> doTelefone = clientes.listarPorTelefone(salaoId, telefone);
        Set<UUID> ids = new HashSet<>();
        if (minha != null) ids.add(minha.getId());
        doTelefone.forEach(c -> ids.add(c.getId()));
        ClienteEntity usar = minha != null ? minha
                : doTelefone.stream().filter(c -> c.getUsuarioSub() == null).findFirst().orElse(null);
        return new Fichas(minha == null ? null : minha.getId(), usar, ids);
    }

    private static boolean temCupom(String codigo) {
        return codigo != null && !codigo.isBlank();
    }

    private SalaoPublicoResponse.Fidelidade fidelidadePublica(UUID salaoId) {
        FidelidadeEntity f = promocaoRepo.fidelidade(salaoId);
        return f == null || !Boolean.TRUE.equals(f.getAtivo()) ? null
                : new SalaoPublicoResponse.Fidelidade(f.getNome(), f.getVisitas(), f.getTipo(), f.getValor());
    }

    private static LocalDateTime limiteCancelamento(AgendamentoEntity a, SalaoEntity s) {
        return a.getInicio().minusHours(s.getAntecedenciaMinHoras());
    }

    private static LocalDateTime inicioMinimo(SalaoEntity s, LocalDateTime agora) {
        return agora.plusHours(s.getAntecedenciaMinHoras());
    }

    private static LocalDate ultimoDia(SalaoEntity s, LocalDateTime agora) {
        return agora.toLocalDate().plusDays(s.getAntecedenciaMaxDias());
    }

    private SalaoEntity salaoOuErro(String slug) {
        SalaoEntity s = saloes.buscarPorSlug(slug);
        if (s == null) throw new NaoEncontradoException("Salão não encontrado.");
        return s;
    }

    private ServicoEntity servicoPublico(SalaoEntity s, UUID servicoId) {
        ServicoEntity sv = servicoId == null ? null : servicos.buscar(servicoId, s.getId());
        if (sv == null || !Boolean.TRUE.equals(sv.getAtivo())) {
            throw new NaoEncontradoException("Serviço não encontrado.");
        }
        MembroEntity m = membros.buscarPorIdNoSalao(sv.getMembroId(), s.getId());
        if (m == null || !Boolean.TRUE.equals(m.getAtende())) {
            throw new NaoEncontradoException("Serviço não encontrado.");
        }
        return sv;
    }

    private AgendamentoEntity porTokenOuErro(String token) {
        AgendamentoEntity a = agendamentos.buscarPorToken(token);
        if (a == null) throw new NaoEncontradoException("Agendamento não encontrado.");
        return a;
    }
}
