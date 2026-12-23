package br.com.elife.service.impl;

import br.com.elife.agenda.AgendaCore;
import br.com.elife.dto.request.AtualizarClienteRequest;
import br.com.elife.dto.request.NotaRequest;
import br.com.elife.dto.response.ClienteResumoResponse;
import br.com.elife.dto.response.FichaClienteResponse;
import br.com.elife.dto.response.SegmentoResponse;
import br.com.elife.entity.*;
import br.com.elife.exception.NaoEncontradoException;
import br.com.elife.exception.ProibidoException;
import br.com.elife.exception.RegraNegocioException;
import br.com.elife.repository.ClienteRepositoryInterface;
import br.com.elife.repository.CrmRepositoryInterface;
import br.com.elife.repository.CrmRepositoryInterface.Retorno;
import br.com.elife.repository.SalaoRepositoryInterface;
import br.com.elife.service.AcessoService;
import br.com.elife.service.CrmServiceInterface;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * CRM do salão: números de cada cliente, ficha, anotações e segmentos prontos para chamar no WhatsApp.
 * Todos os membros veem os clientes do salão; anotação só o autor ou o master apagam.
 */
@ApplicationScoped
@Slf4j
public class CrmService implements CrmServiceInterface {

    @jakarta.inject.Inject
    br.com.elife.storage.FotoStorage fotos;

    /** Quem passou desse tanto sem vir (e sem nada marcado) entra em "sumidos". */
    static final int SUMIDO_SEM_FREQUENCIA_DIAS = 60;
    static final int SUMIDO_MINIMO_DIAS = 30;
    static final double SUMIDO_FATOR_FREQUENCIA = 1.5;
    static final int RETORNO_JANELA_DIAS = 7;
    static final int RETORNO_ATRASO_MAX_DIAS = 21;
    static final int VIP_QUANTOS = 10;
    static final int VIP_VISITAS_MIN = 3;
    /** Entra em "quem mais gasta" quem gastou pelo menos 1,5x a média dos clientes que já vieram. */
    static final double VIP_FATOR_MEDIA = 1.5;
    static final int FALTOSO_MIN = 2;

    private static final DateTimeFormatter DDMM = DateTimeFormatter.ofPattern("dd/MM");

    private final AcessoService acesso;
    private final SalaoRepositoryInterface saloes;
    private final ClienteRepositoryInterface clientes;
    private final CrmRepositoryInterface crm;

    @Inject
    public CrmService(AcessoService acesso, SalaoRepositoryInterface saloes, ClienteRepositoryInterface clientes,
                      CrmRepositoryInterface crm) {
        this.acesso = acesso;
        this.saloes = saloes;
        this.clientes = clientes;
        this.crm = crm;
    }

    @Override
    public List<ClienteResumoResponse> clientes(String sub) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        LocalDateTime agora = AgendaCore.agora(saloes.buscarPorId(eu.getSalaoId()));
        return crm.resumos(eu.getSalaoId(), agora).stream().map(r -> resumo(r, agora.toLocalDate())).toList();
    }

    @Override
    public List<SegmentoResponse> segmentos(String sub) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        LocalDateTime agora = AgendaCore.agora(saloes.buscarPorId(eu.getSalaoId()));
        LocalDate hoje = agora.toLocalDate();
        List<ClienteResumoResponse> todos = crm.resumos(eu.getSalaoId(), agora).stream().map(r -> resumo(r, hoje)).toList();
        Map<UUID, ClienteResumoResponse> porId = todos.stream().collect(Collectors.toMap(ClienteResumoResponse::id, Function.identity()));

        // Retorno: o serviço tem prazo para refazer e ele está chegando (ou passou há pouco).
        List<SegmentoResponse.Item> retorno = new ArrayList<>();
        Set<UUID> emRetorno = new HashSet<>();
        crm.retornos(eu.getSalaoId()).stream()
                .map(r -> Map.entry(r, r.inicio().toLocalDate().plusDays(r.retornoDias())))
                .filter(e -> !e.getValue().isAfter(hoje.plusDays(RETORNO_JANELA_DIAS))
                        && !e.getValue().isBefore(hoje.minusDays(RETORNO_ATRASO_MAX_DIAS)))
                .sorted(Map.Entry.comparingByValue())
                .forEach(e -> {
                    ClienteResumoResponse c = porId.get(e.getKey().clienteId());
                    if (c == null || c.proximo() != null) return;
                    // Se voltou depois para outro serviço, conta a partir do último atendimento dele mesmo assim.
                    long dias = ChronoUnit.DAYS.between(e.getKey().inicio().toLocalDate(), hoje);
                    String quando = e.getValue().isBefore(hoje) ? "passou do retorno em " + e.getValue().format(DDMM)
                            : e.getValue().isEqual(hoje) ? "retorno previsto para hoje" : "retorno previsto em " + e.getValue().format(DDMM);
                    retorno.add(item(c, "Fez " + e.getKey().servicoNome() + " há " + dias + " dias · " + quando,
                            e.getKey().servicoNome()));
                    emRetorno.add(c.id());
                });

        List<SegmentoResponse.Item> sumidos = todos.stream()
                .filter(c -> c.proximo() == null && c.diasSemVir() != null && !emRetorno.contains(c.id()))
                .filter(c -> c.diasSemVir() > limiteSumido(c.frequenciaDias()))
                .sorted(Comparator.comparingLong(ClienteResumoResponse::gastoCentavos).reversed())
                .map(c -> item(c, "Não vem há " + c.diasSemVir() + " dias"
                        + (c.frequenciaDias() != null ? " (costumava vir a cada " + c.frequenciaDias() + ")" : ""), null))
                .toList();

        List<SegmentoResponse.Item> aniversario = todos.stream()
                .filter(c -> c.dataNascimento() != null && c.dataNascimento().getMonth() == hoje.getMonth())
                .sorted(Comparator.comparingInt(c -> c.dataNascimento().getDayOfMonth()))
                .map(c -> item(c, c.dataNascimento().getDayOfMonth() == hoje.getDayOfMonth() ? "Faz aniversário hoje"
                        : "Aniversário dia " + c.dataNascimento().getDayOfMonth(), null))
                .toList();

        double mediaGasto = todos.stream().filter(c -> c.visitas() > 0).mapToLong(ClienteResumoResponse::gastoCentavos).average().orElse(0);
        List<SegmentoResponse.Item> vip = todos.stream()
                .filter(c -> c.visitas() >= VIP_VISITAS_MIN && c.gastoCentavos() > 0 && c.gastoCentavos() >= mediaGasto * VIP_FATOR_MEDIA)
                .sorted(Comparator.comparingLong(ClienteResumoResponse::gastoCentavos).reversed())
                .limit(VIP_QUANTOS)
                .map(c -> item(c, reais(c.gastoCentavos()) + " em " + c.visitas() + " visitas", null))
                .toList();

        List<SegmentoResponse.Item> faltosos = todos.stream()
                .filter(c -> c.faltas() >= FALTOSO_MIN)
                .sorted(Comparator.comparingInt(ClienteResumoResponse::faltas).reversed())
                .map(c -> item(c, "Faltou " + c.faltas() + " vezes" + (c.proximo() != null ? " · tem horário marcado" : ""), null))
                .toList();

        return List.of(
                new SegmentoResponse("retorno", "Hora do retorno",
                        "Clientes cujo serviço está na hora de refazer e que ainda não marcaram.",
                        "Oi, {nome}! Já está chegando a hora de refazer seu {servico} aqui no {salao}. Quer garantir seu horário? É só escolher por aqui: {link}",
                        retorno),
                new SegmentoResponse("sumidos", "Sumidos",
                        "Não voltam faz bem mais tempo que o costume deles e não têm nada marcado.",
                        "Oi, {nome}! Sentimos sua falta aqui no {salao}. Que tal marcar um horário? Você escolhe o melhor dia por aqui: {link}",
                        sumidos),
                new SegmentoResponse("aniversario", "Aniversariantes do mês",
                        "Uma mensagem no aniversário aproxima e costuma virar agendamento.",
                        "Feliz aniversário, {nome}! Toda a equipe do {salao} deseja um dia lindo para você. Quando quiser comemorar com a gente: {link}",
                        aniversario),
                new SegmentoResponse("vip", "Quem mais gasta",
                        "Gastaram bem acima da média do salão. Vale um cuidado especial.",
                        "Oi, {nome}! Obrigado por confiar no {salao}. Você é muito especial para a gente. Seu próximo horário pode ser marcado por aqui: {link}",
                        vip),
                new SegmentoResponse("faltosos", "Faltam com frequência",
                        "Faltaram 2 vezes ou mais. Vale confirmar sempre na véspera.",
                        "Oi, {nome}! Tudo bem? Para não perder seu horário, pode confirmar respondendo esta mensagem? Obrigado!",
                        faltosos));
    }

    @Override
    public FichaClienteResponse ficha(String sub, UUID clienteId) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        return montarFicha(eu, clienteId);
    }

    @Override
    public FichaClienteResponse atualizar(String sub, UUID clienteId, AtualizarClienteRequest r) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        ClienteEntity c = clienteOuErro(clienteId, eu.getSalaoId());
        String cuidados = r.cuidados() == null || r.cuidados().isBlank() ? null : r.cuidados().trim();
        if (cuidados != null && c.getCuidadosConsentidoEm() == null && !Boolean.TRUE.equals(r.consentimentoCuidados())) {
            throw new RegraNegocioException("consentimento_obrigatorio",
                    "Alergias e restrições são dados de saúde. Confirme que o cliente autorizou guardar essa informação.");
        }
        List<String> etiquetas = r.etiquetas() == null ? List.of() : r.etiquetas().stream()
                .filter(Objects::nonNull).map(String::trim).filter(e -> !e.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new)).stream().toList();
        c.setNome(r.nome().trim());
        c.setTelefone(vazioNulo(r.telefone()));
        c.setEmail(vazioNulo(r.email()));
        c.setObservacoes(vazioNulo(r.observacoes()));
        c.setDataNascimento(r.dataNascimento());
        c.setEtiquetas(etiquetas);
        c.setComoConheceu(r.comoConheceu());
        c.setAceitaMensagens(Boolean.TRUE.equals(r.aceitaMensagens()));
        c.setCuidados(cuidados);
        clientes.atualizarFicha(c);
        log.info("[CRM_SVC] Ficha atualizada cliente={} por={}", clienteId, sub);
        return montarFicha(eu, clienteId);
    }

    @Override
    public FichaClienteResponse novaNota(String sub, String autorNome, UUID clienteId, NotaRequest r) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        clienteOuErro(clienteId, eu.getSalaoId());
        crm.inserirNota(ClienteNotaEntity.builder().salaoId(eu.getSalaoId()).clienteId(clienteId)
                .autorSub(sub).autorNome(autorNome == null || autorNome.isBlank() ? eu.getNome() : autorNome)
                .texto(r.texto().trim()).build());
        return montarFicha(eu, clienteId);
    }

    @Override
    public void apagarNota(String sub, UUID notaId) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        ClienteNotaEntity n = crm.buscarNota(notaId, eu.getSalaoId());
        if (n == null) throw new NaoEncontradoException("Anotação não encontrada.");
        if (!eu.isMaster() && !sub.equals(n.getAutorSub())) {
            throw new ProibidoException("Só quem escreveu ou o master podem apagar essa anotação.");
        }
        crm.apagarNota(notaId, eu.getSalaoId());
    }

    private FichaClienteResponse montarFicha(MembroEntity eu, UUID clienteId) {
        ClienteEntity c = clienteOuErro(clienteId, eu.getSalaoId());
        LocalDateTime agora = AgendaCore.agora(saloes.buscarPorId(eu.getSalaoId()));
        ClienteResumoEntity r = crm.resumos(eu.getSalaoId(), agora).stream()
                .filter(x -> x.getCliente().getId().equals(clienteId)).findFirst().orElseThrow();
        FichaClienteResponse.Retorno retorno = crm.retornos(eu.getSalaoId()).stream()
                .filter(x -> x.clienteId().equals(clienteId)).findFirst()
                .map(x -> new FichaClienteResponse.Retorno(x.servicoNome(), x.inicio().toLocalDate().plusDays(x.retornoDias())))
                .orElse(null);
        return new FichaClienteResponse(resumo(r, agora.toLocalDate()), c.getObservacoes(), c.getComoConheceu(),
                c.getCuidados(), c.getCuidadosConsentidoEm(), retorno,
                crm.historico(clienteId, eu.getSalaoId()).stream().map(h -> new FichaClienteResponse.Historico(
                        h.id(), h.inicio(), h.servicoNome(), h.membroNome(), h.precoCentavos(), h.status(), h.origem())).toList(),
                crm.notas(clienteId, eu.getSalaoId()).stream().map(n -> new FichaClienteResponse.Nota(
                        n.getId(), n.getAutorNome(), n.getTexto(), n.getCriadoEm(),
                        eu.isMaster() || n.getAutorSub().equals(eu.getUsuarioSub()))).toList());
    }

    static int limiteSumido(Integer frequenciaDias) {
        if (frequenciaDias == null) return SUMIDO_SEM_FREQUENCIA_DIAS;
        return Math.max(SUMIDO_MINIMO_DIAS, (int) Math.round(frequenciaDias * SUMIDO_FATOR_FREQUENCIA));
    }

    ClienteResumoResponse resumo(ClienteResumoEntity r, LocalDate hoje) {
        ClienteEntity c = r.getCliente();
        Integer frequencia = r.getVisitas() >= 2 && r.getPrimeiraVisita() != null
                ? (int) Math.round(ChronoUnit.DAYS.between(r.getPrimeiraVisita(), r.getUltimaVisita()) / (double) (r.getVisitas() - 1))
                : null;
        Integer semVir = r.getUltimaVisita() == null ? null : (int) ChronoUnit.DAYS.between(r.getUltimaVisita().toLocalDate(), hoje);
        return new ClienteResumoResponse(c.getId(), c.getNome(), c.getTelefone(), c.getEmail(),
                c.getEtiquetas() == null ? List.of() : c.getEtiquetas(), Boolean.TRUE.equals(c.getAceitaMensagens()),
                c.getDataNascimento(), r.getVisitas(), r.getGastoCentavos(),
                r.getVisitas() == 0 ? 0 : r.getGastoCentavos() / r.getVisitas(),
                r.getPrimeiraVisita(), r.getUltimaVisita(), r.getProximo(), r.getFaltas(), frequencia, semVir,
                r.getProfissionalPreferido(), fotos.urlLeitura(c.getFotoKey()));
    }

    private static SegmentoResponse.Item item(ClienteResumoResponse c, String motivo, String servico) {
        return new SegmentoResponse.Item(c.id(), c.nome(), c.telefone(), c.aceitaMensagens(), motivo, servico, c.fotoUrl());
    }

    private static String reais(long centavos) {
        return String.format(new Locale("pt", "BR"), "R$ %,.2f", centavos / 100.0);
    }

    private static String vazioNulo(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private ClienteEntity clienteOuErro(UUID id, UUID salaoId) {
        ClienteEntity c = clientes.buscar(id, salaoId);
        if (c == null) throw new NaoEncontradoException("Cliente não encontrado.");
        return c;
    }
}
