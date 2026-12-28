package br.com.elife.service.impl;

import br.com.elife.agenda.AgendaCore;
import br.com.elife.dto.request.CupomRequest;
import br.com.elife.dto.request.FidelidadeRequest;
import br.com.elife.dto.request.ValidarCupomRequest;
import br.com.elife.dto.response.*;
import br.com.elife.entity.*;
import br.com.elife.exception.NaoEncontradoException;
import br.com.elife.exception.RegraNegocioException;
import br.com.elife.repository.ClienteRepositoryInterface;
import br.com.elife.repository.PromocaoRepositoryInterface;
import br.com.elife.repository.PromocaoRepositoryInterface.Contagem;
import br.com.elife.repository.SalaoRepositoryInterface;
import br.com.elife.repository.ServicoRepositoryInterface;
import br.com.elife.repository.support.JdbcRunner;
import br.com.elife.service.AcessoService;
import br.com.elife.service.PromocaoServiceInterface;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Cupons de desconto (o master cria e personaliza) e programa de fidelidade (a cada N visitas concluídas,
 * o cliente ganha um cupom pessoal de uso único).
 */
@Slf4j
@ApplicationScoped
public class PromocaoService implements PromocaoServiceInterface {

    private static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String[] DIAS = {"", "segunda", "terça", "quarta", "quinta", "sexta", "sábado", "domingo"};

    private final AcessoService acesso;
    private final SalaoRepositoryInterface saloes;
    private final ServicoRepositoryInterface servicos;
    private final ClienteRepositoryInterface clientes;
    private final PromocaoRepositoryInterface promocoes;

    @Inject
    public PromocaoService(AcessoService acesso, SalaoRepositoryInterface saloes, ServicoRepositoryInterface servicos,
                           ClienteRepositoryInterface clientes, PromocaoRepositoryInterface promocoes) {
        this.acesso = acesso;
        this.saloes = saloes;
        this.servicos = servicos;
        this.clientes = clientes;
        this.promocoes = promocoes;
    }

    // ------------------------------------------------------------------ cupons

    @Override
    public List<CupomResponse> cupons(String sub) {
        MembroEntity eu = acesso.masterObrigatorio(sub);
        LocalDate hoje = hoje(eu.getSalaoId());
        return promocoes.listar(eu.getSalaoId()).stream().map(c -> CupomResponse.de(c, hoje)).toList();
    }

    @Override
    public CupomResponse criar(String sub, CupomRequest r) {
        MembroEntity eu = acesso.masterObrigatorio(sub);
        CupomEntity c = deRequest(r, CupomEntity.builder().salaoId(eu.getSalaoId()).origem(CupomEntity.MANUAL).build());
        if (promocoes.buscarPorCodigo(eu.getSalaoId(), c.getCodigo()) != null) throw codigoEmUso(c.getCodigo());
        UUID id;
        try {
            id = promocoes.inserir(c);
        } catch (JdbcRunner.JdbcException e) {
            throw codigoEmUso(c.getCodigo());
        }
        log.info("[PROMOCAO_SVC] Cupom criado salao={} codigo={} {} {}", eu.getSalaoId(), c.getCodigo(), c.getTipo(), c.getValor());
        return CupomResponse.de(promocoes.buscar(id, eu.getSalaoId()), hoje(eu.getSalaoId()));
    }

    @Override
    public CupomResponse atualizar(String sub, UUID id, CupomRequest r) {
        MembroEntity eu = acesso.masterObrigatorio(sub);
        CupomEntity atual = manualOuErro(id, eu.getSalaoId());
        CupomEntity c = deRequest(r, atual.toBuilder().build());
        CupomEntity outro = promocoes.buscarPorCodigo(eu.getSalaoId(), c.getCodigo());
        if (outro != null && !outro.getId().equals(id)) throw codigoEmUso(c.getCodigo());
        promocoes.atualizar(c);
        log.info("[PROMOCAO_SVC] Cupom atualizado id={} codigo={} ativo={}", id, c.getCodigo(), c.getAtivo());
        return CupomResponse.de(promocoes.buscar(id, eu.getSalaoId()), hoje(eu.getSalaoId()));
    }

    @Override
    public void apagar(String sub, UUID id) {
        MembroEntity eu = acesso.masterObrigatorio(sub);
        CupomEntity c = manualOuErro(id, eu.getSalaoId());
        if (c.getUsos() > 0) {
            throw new RegraNegocioException("cupom_usado",
                    "Esse cupom já foi usado e fica no histórico dos atendimentos. Pause-o em vez de apagar.");
        }
        promocoes.apagar(id, eu.getSalaoId());
        log.info("[PROMOCAO_SVC] Cupom apagado id={} codigo={}", id, c.getCodigo());
    }

    @Override
    public CupomAplicadoResponse validarNoPainel(String sub, ValidarCupomRequest r) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        SalaoEntity s = saloes.buscarPorId(eu.getSalaoId());
        ServicoEntity sv = servicos.buscar(r.servicoId(), s.getId());
        if (sv == null) throw new NaoEncontradoException("Serviço não encontrado.");
        return aplicar(s, r.codigo(), sv, r.inicio(), r.clienteId(), r.clienteId() == null ? List.of() : List.of(r.clienteId())).resposta();
    }

    @Override
    public Aplicacao aplicar(SalaoEntity s, String codigoInformado, ServicoEntity sv, LocalDateTime inicio, UUID dono,
                             Collection<UUID> fichas) {
        String codigo = normalizar(codigoInformado);
        CupomEntity c = codigo.isEmpty() ? null : promocoes.buscarPorCodigo(s.getId(), codigo);
        if (c == null || !Boolean.TRUE.equals(c.getAtivo())) throw invalido("Cupom não encontrado. Confira o código.");
        int preco = sv.getPrecoCentavos();
        LocalDate hoje = AgendaCore.agora(s).toLocalDate();
        LocalDate dia = inicio.toLocalDate();

        if (CupomEntity.FIDELIDADE.equals(c.getOrigem()) && (dono == null || !dono.equals(c.getClienteId()))) {
            throw invalido("Esse cupom é pessoal: entre na conta de quem ganhou ou peça ao salão para aplicar.");
        }
        if (c.getValidoAte() != null && (c.getValidoAte().isBefore(hoje) || c.getValidoAte().isBefore(dia))) {
            throw invalido("Esse cupom vale para horários até " + br(c.getValidoAte()) + ".");
        }
        if (c.getValidoDe() != null && c.getValidoDe().isAfter(dia)) {
            throw invalido("Esse cupom vale para horários a partir de " + br(c.getValidoDe()) + ".");
        }
        if (c.getLimiteUsos() != null && c.getUsos() >= c.getLimiteUsos()) {
            throw invalido("Esse cupom já atingiu o limite de usos.");
        }
        if (c.getDiasSemana() != null && !c.getDiasSemana().isEmpty() && !c.getDiasSemana().contains(dia.getDayOfWeek().getValue())) {
            throw invalido("Esse cupom vale só " + diasTexto(c.getDiasSemana()) + ".");
        }
        if (c.getCategorias() != null && !c.getCategorias().isEmpty() && !c.getCategorias().contains(sv.getCategoria())) {
            throw invalido("Esse cupom não vale para esse serviço.");
        }
        if (c.getMinimoCentavos() != null && preco < c.getMinimoCentavos()) {
            throw invalido("Esse cupom vale para serviços a partir de " + reais(c.getMinimoCentavos()) + ".");
        }
        if (Boolean.TRUE.equals(c.getSoPrimeiraVisita()) && fichas.stream().anyMatch(promocoes::clienteJaVeio)) {
            throw invalido("Esse cupom é só para a primeira visita.");
        }
        if (c.getLimitePorCliente() != null
                && fichas.stream().mapToLong(f -> promocoes.usosDoCliente(c.getId(), f)).sum() >= c.getLimitePorCliente()) {
            throw invalido("Você já usou esse cupom o máximo de vezes permitido.");
        }
        int desconto = c.descontoSobre(preco);
        return new Aplicacao(c.getId(), c.getCodigo(), c.getDescricao(), preco, desconto, preco - desconto);
    }

    // -------------------------------------------------------------- fidelidade

    @Override
    public FidelidadeResponse fidelidade(String sub) {
        MembroEntity eu = acesso.masterObrigatorio(sub);
        return respostaFidelidade(programaOuPadrao(eu.getSalaoId()));
    }

    @Override
    public FidelidadeResponse salvarFidelidade(String sub, FidelidadeRequest r) {
        MembroEntity eu = acesso.masterObrigatorio(sub);
        if ("PERCENTUAL".equals(r.tipo()) && r.valor() > 100) {
            throw new RegraNegocioException("valor_invalido", "O prêmio em porcentagem vai até 100%.");
        }
        FidelidadeEntity f = FidelidadeEntity.builder().salaoId(eu.getSalaoId()).ativo(r.ativo()).nome(r.nome().trim())
                .visitas(r.visitas()).tipo(r.tipo()).valor(r.valor()).validadeDias(r.validadeDias())
                .minimoCentavos(r.minimoCentavos() == null ? 0 : r.minimoCentavos()).contaDesde(r.contaDesde()).build();
        promocoes.salvarFidelidade(f);
        log.info("[PROMOCAO_SVC] Fidelidade salva salao={} ativo={} visitas={} {} {}", eu.getSalaoId(), f.getAtivo(),
                f.getVisitas(), f.getTipo(), f.getValor());
        verificarTodos(eu.getSalaoId());
        return respostaFidelidade(f);
    }

    @Override
    public FidelidadeClienteResponse fidelidadeDoCliente(String sub, UUID clienteId) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        if (clientes.buscar(clienteId, eu.getSalaoId()) == null) throw new NaoEncontradoException("Cliente não encontrado.");
        FidelidadeClienteResponse r = cartao(eu.getSalaoId(), clienteId);
        if (r != null) return r;
        FidelidadeEntity f = programaOuPadrao(eu.getSalaoId());
        return new FidelidadeClienteResponse(false, f.getNome(), f.getVisitas(), 0, f.getTipo(), f.getValor(),
                premios(clienteId, hoje(eu.getSalaoId())));
    }

    @Override
    public FidelidadeClienteResponse cartao(UUID salaoId, UUID clienteId) {
        FidelidadeEntity f = promocoes.fidelidade(salaoId);
        if (f == null || !Boolean.TRUE.equals(f.getAtivo())) return null;
        Contagem ct = contagem(f, clienteId);
        return new FidelidadeClienteResponse(true, f.getNome(), f.getVisitas(), ct == null ? 0 : carimbos(ct, f),
                f.getTipo(), f.getValor(), premios(clienteId, hoje(salaoId)));
    }

    @Override
    public void verificarPremio(UUID salaoId, UUID clienteId) {
        FidelidadeEntity f = promocoes.fidelidade(salaoId);
        if (f == null || !Boolean.TRUE.equals(f.getAtivo())) return;
        Contagem ct = contagem(f, clienteId);
        if (ct != null) emitir(f, ct);
    }

    @Override
    public void verificarTodos(UUID salaoId) {
        FidelidadeEntity f = promocoes.fidelidade(salaoId);
        if (f == null || !Boolean.TRUE.equals(f.getAtivo())) return;
        promocoes.contagens(f).forEach(ct -> emitir(f, ct));
    }

    /** Emite os prêmios que faltam: um a cada N visitas que contam. */
    private void emitir(FidelidadeEntity f, Contagem ct) {
        int devidos = ct.elegiveis() / f.getVisitas() - ct.premios();
        LocalDate hoje = hoje(f.getSalaoId());
        for (int i = 0; i < devidos; i++) {
            CupomEntity c = CupomEntity.builder().salaoId(f.getSalaoId()).codigo(codigoPremio(f.getSalaoId()))
                    .descricao(f.getNome() + ": prêmio de " + ct.nome().split(" ")[0])
                    .tipo(f.getTipo()).valor(f.getValor()).validoDe(hoje).validoAte(hoje.plusDays(f.getValidadeDias()))
                    .limiteUsos(1).limitePorCliente(1).categorias(List.of()).diasSemana(List.of())
                    .soPrimeiraVisita(false).cor("DOURADO").ativo(true).origem(CupomEntity.FIDELIDADE)
                    .clienteId(ct.clienteId()).build();
            UUID id = promocoes.inserir(c);
            promocoes.registrarPremio(f.getSalaoId(), ct.clienteId(), id);
            log.info("[PROMOCAO_SVC] Prêmio de fidelidade cliente={} cupom={}", ct.clienteId(), c.getCodigo());
        }
    }

    private Contagem contagem(FidelidadeEntity f, UUID clienteId) {
        return promocoes.contagens(f).stream().filter(c -> c.clienteId().equals(clienteId)).findFirst().orElse(null);
    }

    private static int carimbos(Contagem ct, FidelidadeEntity f) {
        return Math.max(0, Math.min(f.getVisitas() - 1, ct.elegiveis() - ct.premios() * f.getVisitas()));
    }

    private List<FidelidadeClienteResponse.Premio> premios(UUID clienteId, LocalDate hoje) {
        return promocoes.doCliente(clienteId).stream()
                .filter(c -> CupomEntity.FIDELIDADE.equals(c.getOrigem()))
                .map(c -> new FidelidadeClienteResponse.Premio(c.getCodigo(), c.getTipo(), c.getValor(), c.getValidoAte(),
                        c.getUsos() > 0, c.getValidoAte() != null && c.getValidoAte().isBefore(hoje)))
                .toList();
    }

    private FidelidadeResponse respostaFidelidade(FidelidadeEntity f) {
        PromocaoRepositoryInterface.Totais t = promocoes.totais(f.getSalaoId());
        List<FidelidadeResponse.Perto> pertos = !Boolean.TRUE.equals(f.getAtivo()) ? List.of()
                : promocoes.contagens(f).stream()
                .map(ct -> new FidelidadeResponse.Perto(ct.clienteId(), ct.nome(), ct.telefone(), carimbos(ct, f)))
                .filter(p -> p.carimbos() > 0)
                .sorted(Comparator.comparingInt(FidelidadeResponse.Perto::carimbos).reversed()
                        .thenComparing(FidelidadeResponse.Perto::nome))
                .limit(8).toList();
        return new FidelidadeResponse(Boolean.TRUE.equals(f.getAtivo()), f.getNome(), f.getVisitas(), f.getTipo(), f.getValor(),
                f.getValidadeDias(), f.getMinimoCentavos(), f.getContaDesde(), t.emitidos(), t.usados(), pertos);
    }

    private FidelidadeEntity programaOuPadrao(UUID salaoId) {
        FidelidadeEntity f = promocoes.fidelidade(salaoId);
        if (f != null) return f;
        return FidelidadeEntity.builder().salaoId(salaoId).ativo(false).nome("Cartão fidelidade").visitas(10)
                .tipo(CupomEntity.PERCENTUAL).valor(50).validadeDias(60).minimoCentavos(0).contaDesde(hoje(salaoId)).build();
    }

    // ------------------------------------------------------------------ apoio

    private CupomEntity deRequest(CupomRequest r, CupomEntity c) {
        if (CupomEntity.PERCENTUAL.equals(r.tipo()) && r.valor() > 100) {
            throw new RegraNegocioException("valor_invalido", "O desconto em porcentagem vai até 100%.");
        }
        if (r.validoDe() != null && r.validoAte() != null && r.validoAte().isBefore(r.validoDe())) {
            throw new RegraNegocioException("periodo_invalido", "A data final precisa ser depois da inicial.");
        }
        c.setCodigo(normalizar(r.codigo()));
        c.setDescricao(r.descricao() == null || r.descricao().isBlank() ? null : r.descricao().trim());
        c.setTipo(r.tipo());
        c.setValor(r.valor());
        c.setValidoDe(r.validoDe());
        c.setValidoAte(r.validoAte());
        c.setLimiteUsos(r.limiteUsos());
        c.setLimitePorCliente(r.limitePorCliente());
        c.setMinimoCentavos(r.minimoCentavos() == null || r.minimoCentavos() == 0 ? null : r.minimoCentavos());
        c.setCategorias(r.categorias() == null ? List.of() : r.categorias().stream().distinct().toList());
        c.setDiasSemana(r.diasSemana() == null ? List.of() : r.diasSemana().stream().distinct().sorted().toList());
        c.setSoPrimeiraVisita(Boolean.TRUE.equals(r.soPrimeiraVisita()));
        c.setCor(r.cor() == null ? "VINHO" : r.cor());
        c.setAtivo(!Boolean.FALSE.equals(r.ativo()));
        return c;
    }

    private CupomEntity manualOuErro(UUID id, UUID salaoId) {
        CupomEntity c = promocoes.buscar(id, salaoId);
        if (c == null || !CupomEntity.MANUAL.equals(c.getOrigem())) throw new NaoEncontradoException("Cupom não encontrado.");
        return c;
    }

    private String codigoPremio(UUID salaoId) {
        for (int t = 0; t < 10; t++) {
            StringBuilder sb = new StringBuilder("FIEL-");
            for (int i = 0; i < 6; i++) sb.append(LETRAS.charAt(RANDOM.nextInt(LETRAS.length())));
            if (promocoes.buscarPorCodigo(salaoId, sb.toString()) == null) return sb.toString();
        }
        throw new IllegalStateException("Não foi possível gerar código único de prêmio");
    }

    private LocalDate hoje(UUID salaoId) {
        return AgendaCore.agora(saloes.buscarPorId(salaoId)).toLocalDate();
    }

    public static String normalizar(String codigo) {
        return codigo == null ? "" : codigo.trim().toUpperCase(Locale.ROOT);
    }

    private static RegraNegocioException invalido(String msg) {
        return new RegraNegocioException("cupom_invalido", msg);
    }

    private static RegraNegocioException codigoEmUso(String codigo) {
        return new RegraNegocioException("codigo_em_uso", "Já existe um cupom com o código " + codigo + ".");
    }

    private static String br(LocalDate d) {
        return String.format("%02d/%02d/%d", d.getDayOfMonth(), d.getMonthValue(), d.getYear());
    }

    private static String reais(int centavos) {
        return String.format(Locale.forLanguageTag("pt-BR"), "R$ %,.2f", centavos / 100.0);
    }

    private static String diasTexto(List<Integer> dias) {
        List<String> n = dias.stream().map(d -> DIAS[d]).toList();
        return n.size() == 1 ? "na " + n.get(0) : "de " + String.join(", ", n.subList(0, n.size() - 1)) + " e " + n.get(n.size() - 1);
    }
}
