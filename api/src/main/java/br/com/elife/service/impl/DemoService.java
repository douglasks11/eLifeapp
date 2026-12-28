package br.com.elife.service.impl;

import br.com.elife.auth.DemoTokenIssuer;
import br.com.elife.dto.request.DemoLoginRequest;
import br.com.elife.dto.response.DemoLoginResponse;
import br.com.elife.dto.response.DemoPersonaResponse;
import br.com.elife.dto.response.UsuarioResponse;
import br.com.elife.entity.ClienteEntity;
import br.com.elife.entity.MembroEntity;
import br.com.elife.entity.SalaoEntity;
import br.com.elife.exception.NaoEncontradoException;
import br.com.elife.exception.RegraNegocioException;
import br.com.elife.repository.ClienteRepositoryInterface;
import br.com.elife.repository.MembroRepositoryInterface;
import br.com.elife.repository.SalaoRepositoryInterface;
import br.com.elife.repository.support.JdbcRunner;
import br.com.elife.service.DemoServiceInterface;
import br.com.elife.service.PromocaoServiceInterface;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.sql.Connection;
import java.util.List;
import java.util.UUID;

/**
 * Modo demonstração: usuários fake com login sem senha, ao lado do login real pelo Casdoor.
 * Só funciona com elife.demo.enabled=true (perfis dev e test).
 */
@ApplicationScoped
@Slf4j
public class DemoService implements DemoServiceInterface {

    @jakarta.inject.Inject
    br.com.elife.storage.FotoStorage fotos;

    record Persona(String chave, String sub, String nome, String email, String papel, String descricao) {
    }

    static final List<Persona> PERSONAS = List.of(
            new Persona("master", "demo-master", "Carla Mendes", "carla@exemplo.com", "MASTER",
                    "Dona do salão: vê tudo, configura o salão e a equipe. Também atende."),
            new Persona("prof1", "demo-prof-1", "Rafael Souza", "rafael@exemplo.com", "PROFISSIONAL",
                    "Barbeiro: vê a própria agenda e os próprios serviços."),
            new Persona("prof2", "demo-prof-2", "Juliana Lima", "juliana@exemplo.com", "PROFISSIONAL",
                    "Cabeleireira: vê a própria agenda e os próprios serviços."),
            new Persona("cliente", "demo-cliente", "Ana Ribeiro", "ana@exemplo.com", null,
                    "Cliente do salão: agenda pelo link público."),
            new Persona("admin", "demo-admin", "Sofia Prado", "sofia@exemplo.com", null,
                    "SYSTEM_ADMIN: números e manutenção do sistema inteiro."),
            new Persona("novo", null, "Nova conta demo", null, null,
                    "Conta zerada, para testar o cadastro de um salão do zero.")
    );

    private final boolean habilitado;
    private final JdbcRunner jdbc;
    private final SalaoRepositoryInterface saloes;
    private final MembroRepositoryInterface membros;
    private final ClienteRepositoryInterface clientes;
    private final DemoTokenIssuer tokens;
    private final PromocaoServiceInterface promocoes;

    @Inject
    public DemoService(@ConfigProperty(name = "elife.demo.enabled") boolean habilitado, JdbcRunner jdbc,
                       SalaoRepositoryInterface saloes, MembroRepositoryInterface membros,
                       ClienteRepositoryInterface clientes, DemoTokenIssuer tokens, PromocaoServiceInterface promocoes) {
        this.habilitado = habilitado;
        this.jdbc = jdbc;
        this.saloes = saloes;
        this.membros = membros;
        this.clientes = clientes;
        this.tokens = tokens;
        this.promocoes = promocoes;
    }

    void aoIniciar(@Observes StartupEvent ev) {
        if (!habilitado) return;
        jdbc.inTransaction(this::garantirAdminDemo);
        if (!saloes.demoExiste()) {
            UUID id = jdbc.inTransaction(this::semear);
            promocoes.verificarTodos(id);
            log.info("[DEMO_SVC] Salão demo criado");
        }
    }

    @Override
    public boolean habilitado() {
        return habilitado;
    }

    @Override
    public List<DemoPersonaResponse> personas() {
        exigirHabilitado();
        return PERSONAS.stream()
                .map(p -> new DemoPersonaResponse(p.chave(), p.nome(), p.email(), p.papel(), p.descricao()))
                .toList();
    }

    @Override
    public DemoLoginResponse login(DemoLoginRequest r) {
        exigirHabilitado();
        Persona p = PERSONAS.stream().filter(x -> x.chave().equals(r.persona())).findFirst()
                .orElseThrow(() -> new RegraNegocioException("persona_invalida", "Persona demo desconhecida: " + r.persona()));
        String sub = p.sub();
        String nome = p.nome();
        String email = p.email();
        if (sub == null) {
            String id = UUID.randomUUID().toString().substring(0, 8);
            sub = "demo-novo-" + id;
            nome = r.nome() != null && !r.nome().isBlank() ? r.nome().trim() : "Conta demo " + id;
            email = "novo." + id + "@exemplo.com";
        }
        log.info("[DEMO_SVC] Login demo persona={} sub={}", p.chave(), sub);
        return new DemoLoginResponse(tokens.emitir(sub, nome, email), new UsuarioResponse(sub, nome, email));
    }

    @Override
    public void resetar() {
        exigirHabilitado();
        SalaoEntity antigo = saloes.buscarPorSlug("studio-demo");
        if (antigo != null) fotos.apagarPrefixo("saloes/" + antigo.getId() + "/");
        UUID id = jdbc.inTransaction(c -> {
            int apagados = saloes.apagarDadosDemo(c);
            UUID novo = semear(c);
            log.info("[DEMO_SVC] Dados demo resetados ({} salões apagados)", apagados);
            return novo;
        });
        // Prêmios de fidelidade do histórico semeado (fora da transação: o serviço usa conexões próprias).
        promocoes.verificarTodos(id);
    }

    private static final java.util.Map<String, String> BIOS = java.util.Map.of(
            "master", "Cabeleireira há 12 anos, especialista em coloração e cortes femininos.",
            "prof1", "Barbeiro. Degradê, barba desenhada e pigmentação.",
            "prof2", "Cortes femininos, progressiva e manicure. Atende também aos sábados de manhã.");

    /** Só roda com o modo demo ligado; em produção essa conta não existe. */
    private int garantirAdminDemo(Connection c) {
        return jdbc.updateOn(c, br.com.elife.constants.Querys.QUERY_DEMO_ADMIN, new Object[]{"demo-admin", "Sofia Prado", "sofia@exemplo.com"});
    }

    private UUID semear(Connection c) {
        jdbc.updateOn(c, br.com.elife.constants.Querys.QUERY_DEMO_CONTAS_DELETE, new Object[]{});
        garantirAdminDemo(c);
        SalaoEntity salao = saloes.inserir(c, SalaoEntity.builder()
                .nome("Studio Demo elifee").slug("studio-demo")
                .publico("UNISSEX").telefone("(11) 4000-0000").endereco("Rua das Flores, 100")
                .cidade("São Paulo").uf("SP").demo(true).build());
        java.util.Map<String, UUID> ids = new java.util.HashMap<>();
        for (Persona p : PERSONAS) {
            if (p.papel() == null) continue;
            MembroEntity m = membros.inserir(c, MembroEntity.builder()
                    .salaoId(salao.getId()).usuarioSub(p.sub()).nome(p.nome()).email(p.email())
                    .papel(p.papel()).atende(true).build());
            jdbc.queryOneOn(c, br.com.elife.constants.Querys.QUERY_USUARIO_REGISTRAR_ACESSO, new Object[]{p.sub(), p.nome(), p.email()}, rs -> 1);
            ids.put(p.chave(), m.getId());
            jdbc.updateOn(c, br.com.elife.constants.Querys.QUERY_MEMBRO_UPDATE_BIO, new Object[]{BIOS.get(p.chave()), m.getId()});
        }
        semearCatalogoEJornada(c, salao.getId(), ids);
        String[][] cls = {
                {"Ana Ribeiro", "(11) 90000-0001", "demo-cliente", "Prefere horários no fim da tarde"},
                {"Bruno Carvalho", "(11) 90000-0002", null, "Corte degradê, máquina 1 nas laterais"},
                {"Camila Torres", "(11) 90000-0003", null, null},
                {"Diego Almeida", "(11) 90000-0004", null, null},
                {"Eduarda Nunes", "(11) 90000-0005", null, "Coloração 7.1 + matizador"},
                {"Felipe Rocha", "(11) 90000-0006", null, "Barba toda quinzena"},
                {"Gabriela Pires", "(11) 90000-0007", null, null},
                {"Henrique Dias", "(11) 90000-0008", null, null},
        };
        java.util.List<UUID> clienteIds = new java.util.ArrayList<>();
        for (String[] cl : cls) {
            clienteIds.add(clientes.inserir(c, ClienteEntity.builder().salaoId(salao.getId()).nome(cl[0]).telefone(cl[1])
                    .usuarioSub(cl[2]).observacoes(cl[3]).aceitaMensagens(true).build()).getId());
        }
        semearAgendamentos(c, salao.getId(), ids, clienteIds);
        semearCrm(c, salao.getId(), ids, clienteIds);
        semearPromocoes(c, salao.getId());
        return salao.getId();
    }

    /** Cupons de exemplo (um de cada jeito) e o cartão fidelidade ligado: a cada 5 visitas, 30% de desconto. */
    private void semearPromocoes(Connection c, UUID salaoId) {
        java.time.LocalDate hoje = java.time.LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo"));
        // {código, descrição, tipo, valor, até (dias a partir de hoje, null = sem fim), limite usos, por cliente, mínimo, dias, 1ª visita, cor, ativo}
        Object[][] cupons = {
                {"BEMVINDA15", "15% na primeira visita", "PERCENTUAL", 15, null, null, 1, null, new Integer[0], true, "CORAL", true},
                {"TERCAQUARTA", "20% às terças e quartas", "PERCENTUAL", 20, null, null, null, null, new Integer[]{2, 3}, false, "VERDE", true},
                {"NATAL30", "R$ 30 de presente de Natal", "VALOR", 3000, 10, 20, 1, 15000, new Integer[0], false, "DOURADO", true},
                {"INDICOU10", "Quem indica ganha R$ 10", "VALOR", 1000, null, null, 1, null, new Integer[0], false, "AZUL", false},
        };
        for (Object[] x : cupons) {
            jdbc.queryOneOn(c, br.com.elife.constants.Querys.QUERY_CUPOM_INSERT, new Object[]{
                    salaoId, x[0], x[1], x[2], x[3], null, x[4] == null ? null : hoje.plusDays((Integer) x[4]), x[5], x[6], x[7],
                    new String[0], x[8], x[9], x[10], x[11], "MANUAL", null}, rs -> 1);
        }
        jdbc.updateOn(c, br.com.elife.constants.Querys.QUERY_FIDELIDADE_SALVAR, new Object[]{
                salaoId, true, "Cartão fidelidade", 5, "PERCENTUAL", 30, 60, 0, hoje.minusYears(1)});
    }

    /** Serviços, jornada semanal e um bloqueio de exemplo (Fase 2). */
    private void semearCatalogoEJornada(Connection c, UUID salaoId, java.util.Map<String, UUID> ids) {
        // {chave, nome, categoria, duração, intervalo, preço em centavos}
        Object[][] servicos = {
                {"master", "Corte feminino", "CORTE", 60, 10, 9000, 60},
                {"master", "Escova", "PENTEADO", 45, 5, 6000},
                {"master", "Coloração de raiz", "COLORACAO", 120, 15, 18000, 35},
                {"master", "Hidratação", "TRATAMENTO", 45, 5, 8000, 30},
                {"prof1", "Corte masculino", "CORTE", 30, 5, 4500, 30},
                {"prof1", "Barba", "BARBA", 30, 5, 3500, 15},
                {"prof1", "Corte + barba", "CORTE", 60, 5, 7000, 21},
                {"prof1", "Pigmentação de barba", "BARBA", 40, 10, 5000},
                {"prof2", "Corte feminino", "CORTE", 60, 10, 8500, 60},
                {"prof2", "Progressiva", "QUIMICA", 180, 15, 25000, 120},
                {"prof2", "Penteado", "PENTEADO", 60, 10, 12000},
                {"prof2", "Manicure", "UNHAS", 45, 5, 4000, 15},
        };
        for (Object[] s : servicos) {
            UUID id = jdbc.queryOneOn(c, br.com.elife.constants.Querys.QUERY_SERVICO_INSERT, new Object[]{
                    salaoId, ids.get((String) s[0]), s[1], s[2], null, s[3], s[4], s[5], true, s.length > 6 ? s[6] : null
            }, rs -> rs.getObject("id", UUID.class));
            servicoIds.put(s[0] + "|" + s[1], new Object[]{id, s[1], s[3], s[4], s[5]});
        }
        // {chave, dia (1=seg..7=dom), início, fim}
        java.util.List<Object[]> j = new java.util.ArrayList<>();
        for (int d = 2; d <= 6; d++) {                       // Carla: terça a sábado, pausa para almoço
            j.add(new Object[]{"master", d, "09:00", "12:00"});
            j.add(new Object[]{"master", d, "13:00", "19:00"});
        }
        for (int d = 2; d <= 5; d++) {                       // Rafael: terça a sexta, mais tarde
            j.add(new Object[]{"prof1", d, "10:00", "14:00"});
            j.add(new Object[]{"prof1", d, "15:00", "20:00"});
        }
        j.add(new Object[]{"prof1", 6, "09:00", "16:00"});    // Rafael: sábado corrido
        for (int d = 1; d <= 5; d++) {                       // Juliana: segunda a sexta
            j.add(new Object[]{"prof2", d, "09:00", "12:00"});
            j.add(new Object[]{"prof2", d, "13:00", "18:00"});
        }
        j.add(new Object[]{"prof2", 6, "08:00", "14:00"});
        for (Object[] f : j) {
            jdbc.updateOn(c, br.com.elife.constants.Querys.QUERY_JORNADA_INSERT, new Object[]{
                    ids.get((String) f[0]), ((Integer) f[1]).shortValue(),
                    java.time.LocalTime.parse((String) f[2]), java.time.LocalTime.parse((String) f[3])
            });
        }
        // Juliana em curso na próxima quarta à tarde.
        java.time.LocalDate quarta = java.time.LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo"))
                .with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.WEDNESDAY));
        jdbc.queryOneOn(c, br.com.elife.constants.Querys.QUERY_BLOQUEIO_INSERT, new Object[]{
                ids.get("prof2"), "CURSO", quarta.atTime(14, 0), quarta.atTime(18, 0), "Curso de colorimetria", "demo-master"
        }, rs -> 1);
    }

    /** "chave|nome do serviço" -> {id, nome, duração, intervalo, preço}; preenchido no seed do catálogo. */
    private final java.util.Map<String, Object[]> servicoIds = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Uma semana de movimento (de 2 dias atrás até 5 dias à frente) para a Carla e o Rafael.
     * A Juliana fica sem agendamentos de propósito, para o fluxo de remover profissional funcionar no demo.
     */
    private void semearAgendamentos(Connection c, UUID salaoId, java.util.Map<String, UUID> ids, java.util.List<UUID> clienteIds) {
        java.time.LocalDateTime agora = java.time.LocalDateTime.now(java.time.ZoneId.of("America/Sao_Paulo"));
        java.time.LocalDate hoje = agora.toLocalDate();
        // {chave, dias da semana (ISO), horário, serviço}
        Object[][] grade = {
                {"master", new int[]{2, 3, 4, 5, 6}, "09:00", "Corte feminino"},
                {"master", new int[]{2, 3, 4, 5, 6}, "10:30", "Escova"},
                {"master", new int[]{2, 4, 6}, "14:00", "Coloração de raiz"},
                {"master", new int[]{3, 5}, "16:30", "Hidratação"},
                {"prof1", new int[]{2, 3, 4, 5}, "10:00", "Corte masculino"},
                {"prof1", new int[]{2, 3, 4, 5}, "11:00", "Corte + barba"},
                {"prof1", new int[]{2, 3, 4, 5}, "15:00", "Barba"},
                {"prof1", new int[]{2, 3, 4, 5}, "16:00", "Corte masculino"},
                {"prof1", new int[]{6}, "09:00", "Corte masculino"},
                {"prof1", new int[]{6}, "10:00", "Corte + barba"},
                {"prof1", new int[]{6}, "11:30", "Barba"},
        };
        int n = 0;
        for (int d = -2; d <= 5; d++) {
            java.time.LocalDate dia = hoje.plusDays(d);
            int dow = dia.getDayOfWeek().getValue();
            for (Object[] g : grade) {
                if (java.util.Arrays.stream((int[]) g[1]).noneMatch(x -> x == dow)) continue;
                n++;
                if (n % 3 == 0) continue; // deixa buracos na agenda
                Object[] sv = servicoIds.get(g[0] + "|" + g[3]);
                java.time.LocalDateTime inicio = dia.atTime(java.time.LocalTime.parse((String) g[2]));
                int dur = (Integer) sv[2], intervalo = (Integer) sv[3];
                byte[] tk = new byte[18];
                new java.security.SecureRandom().nextBytes(tk);
                UUID agId = jdbc.queryOneOn(c, br.com.elife.constants.Querys.QUERY_AGENDAMENTO_INSERT, new Object[]{
                        salaoId, ids.get((String) g[0]), clienteIds.get(n % clienteIds.size()), sv[0], sv[1], dur, sv[4],
                        inicio, inicio.plusMinutes(dur), inicio.plusMinutes(dur + intervalo), n % 4 == 0 ? "LINK" : "PAINEL",
                        false, null, java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(tk), "demo-master", null, 0
                }, rs -> rs.getObject("id", UUID.class));
                String status = inicio.isBefore(agora) ? (n % 7 == 0 ? "FALTOU" : "CONCLUIDO") : (n % 2 == 0 ? "CONFIRMADO" : "AGENDADO");
                jdbc.updateOn(c, br.com.elife.constants.Querys.QUERY_AGENDAMENTO_UPDATE_STATUS, new Object[]{status, agId, salaoId});
            }
        }
    }

    /**
     * Fase CRM: histórico de meses para os segmentos terem gente (retorno, sumidos, VIP, faltosos),
     * aniversários no mês atual, etiquetas, cuidados com consentimento e anotações.
     * Os clientes novos aqui não entram na agenda da semana, para os segmentos não dependerem dela.
     */
    private void semearCrm(Connection c, UUID salaoId, java.util.Map<String, UUID> ids, java.util.List<UUID> semana) {
        java.time.LocalDate hoje = java.time.LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo"));
        int diaNiver = Math.min(hoje.getDayOfMonth() + 4, hoje.lengthOfMonth());
        // {nome, telefone, chave, serviço, a cada X dias, última há Y dias, visitas, faltas, aceita, aniversário no mês, etiquetas, origem}
        Object[][] hist = {
                {"Isabela Martins", "(11) 90000-0009", "master", "Coloração de raiz", 35, 32, 5, 0, true, true, "VIP", "INSTAGRAM"},
                {"João Pedro Lima", "(11) 90000-0010", "prof1", "Corte masculino", 21, 58, 6, 0, true, false, "", "INDICACAO"},
                {"Larissa Costa", "(11) 90000-0011", "prof2", "Progressiva", 90, 150, 2, 0, true, false, "Noiva", "GOOGLE"},
                {"Marcos Vieira", "(11) 90000-0012", "prof1", "Corte + barba", 14, 10, 12, 0, true, false, "VIP", "PASSANTE"},
                {"Natália Souza", "(11) 90000-0013", "master", "Escova", 28, 20, 4, 3, true, false, "", "WHATSAPP"},
                {"Otávio Ramos", "(11) 90000-0014", "prof1", "Barba", 0, 70, 1, 0, false, false, "", "INSTAGRAM"},
        };
        int h = 0;
        for (Object[] x : hist) {
            UUID cid = clientes.inserir(c, ClienteEntity.builder().salaoId(salaoId).nome((String) x[0]).telefone((String) x[1])
                    .aceitaMensagens((Boolean) x[8]).build()).getId();
            jdbc.updateOn(c, br.com.elife.constants.Querys.QUERY_DEMO_CLIENTE_CRM, new Object[]{
                    (Boolean) x[9] ? java.time.LocalDate.of(1992, hoje.getMonth(), diaNiver) : java.time.LocalDate.of(1988 + h, 1 + (h * 2) % 12, 10 + h),
                    ((String) x[10]).isEmpty() ? new String[0] : new String[]{(String) x[10]}, x[11], x[8], null, null, cid});
            int cada = (Integer) x[4], ultima = (Integer) x[5], visitas = (Integer) x[6], faltas = (Integer) x[7];
            for (int v = 0; v < visitas + faltas; v++) {
                java.time.LocalDate dia = hoje.minusDays(ultima + (long) v * Math.max(cada, 1));
                passado(c, salaoId, ids.get((String) x[2]), cid, (String) x[2] + "|" + x[3],
                        dia.atTime(9 + h, 0), v >= visitas ? "FALTOU" : "CONCLUIDO");
            }
            h++;
        }
        // Clientes da semana: aniversário, etiquetas e cuidados (alergia guardada com consentimento).
        Object[][] extra = {
                {0, true, "Fim de tarde", "INSTAGRAM", null},
                {2, false, "", "INDICACAO", "Alergia a amônia: usar coloração sem amônia"},
                {4, false, "VIP", "INSTAGRAM", null},
        };
        for (Object[] e : extra) {
            UUID cid = semana.get((Integer) e[0]);
            jdbc.updateOn(c, br.com.elife.constants.Querys.QUERY_DEMO_CLIENTE_CRM, new Object[]{
                    (Boolean) e[1] ? java.time.LocalDate.of(1995, hoje.getMonth(), Math.max(1, hoje.getDayOfMonth() - 3)) : java.time.LocalDate.of(1990, 3, 12),
                    ((String) e[2]).isEmpty() ? new String[0] : new String[]{(String) e[2]}, e[3], true, e[4], e[4], cid});
        }
        // Algumas visitas antigas dos clientes da semana, para a ficha ter história.
        for (int i = 0; i < semana.size(); i++) {
            for (int v = 1; v <= 3; v++) {
                String chave = i % 2 == 0 ? "master|Corte feminino" : "prof1|Corte masculino";
                passado(c, salaoId, ids.get(chave.substring(0, chave.indexOf('|'))), semana.get(i), chave,
                        hoje.minusDays(20L + v * 25L + i).atTime(15, 0), "CONCLUIDO");
            }
        }
        String[][] notas = {
                {"4", "demo-master", "Carla Mendes", "Coloração 7.1 + matizador pérola, 20 volumes, 35 minutos de pausa."},
                {"1", "demo-prof-1", "Rafael Souza", "Degradê com máquina 1 nas laterais, tesoura em cima. Gosta de pomada efeito seco."},
                {"0", "demo-master", "Carla Mendes", "Prefere horários no fim da tarde. Avisar se surgir encaixe às 17h."},
        };
        for (String[] n : notas) {
            jdbc.queryOneOn(c, br.com.elife.constants.Querys.QUERY_NOTA_INSERT, new Object[]{
                    salaoId, semana.get(Integer.parseInt(n[0])), n[1], n[2], n[3]}, rs -> 1);
        }
    }

    /** Atendimento passado já encerrado (concluído ou falta). */
    private void passado(Connection c, UUID salaoId, UUID membroId, UUID clienteId, String servico,
                         java.time.LocalDateTime inicio, String status) {
        Object[] sv = servicoIds.get(servico);
        int dur = (Integer) sv[2], intervalo = (Integer) sv[3];
        byte[] tk = new byte[18];
        new java.security.SecureRandom().nextBytes(tk);
        UUID agId = jdbc.queryOneOn(c, br.com.elife.constants.Querys.QUERY_AGENDAMENTO_INSERT, new Object[]{
                salaoId, membroId, clienteId, sv[0], sv[1], dur, sv[4], inicio, inicio.plusMinutes(dur),
                inicio.plusMinutes(dur + intervalo), "PAINEL", false, null,
                java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(tk), "demo-master", null, 0
        }, rs -> rs.getObject("id", UUID.class));
        jdbc.updateOn(c, br.com.elife.constants.Querys.QUERY_AGENDAMENTO_UPDATE_STATUS, new Object[]{status, agId, salaoId});
    }

    private void exigirHabilitado() {
        if (!habilitado) {
            throw new NaoEncontradoException("Modo demonstração desligado.");
        }
    }
}
