package br.com.elife.service.impl;

import br.com.elife.dto.request.BloqueioRequest;
import br.com.elife.dto.request.JornadaRequest;
import br.com.elife.dto.request.JornadaRequest.Faixa;
import br.com.elife.dto.response.BloqueioResponse;
import br.com.elife.dto.response.JornadaResponse;
import br.com.elife.entity.BloqueioEntity;
import br.com.elife.entity.JornadaIntervaloEntity;
import br.com.elife.entity.MembroEntity;
import br.com.elife.exception.NaoEncontradoException;
import br.com.elife.exception.RegraNegocioException;
import br.com.elife.repository.BloqueioRepositoryInterface;
import br.com.elife.repository.JornadaRepositoryInterface;
import br.com.elife.repository.support.JdbcRunner;
import br.com.elife.service.AcessoService;
import br.com.elife.service.JornadaServiceInterface;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Jornada semanal (faixas por dia) e bloqueios avulsos (folga, férias, curso). */
@ApplicationScoped
@Slf4j
public class JornadaService implements JornadaServiceInterface {

    private static final String[] DIAS = {"", "segunda", "terça", "quarta", "quinta", "sexta", "sábado", "domingo"};

    private final JdbcRunner jdbc;
    private final JornadaRepositoryInterface jornadas;
    private final BloqueioRepositoryInterface bloqueios;
    private final AcessoService acesso;

    @Inject
    public JornadaService(JdbcRunner jdbc, JornadaRepositoryInterface jornadas,
                          BloqueioRepositoryInterface bloqueios, AcessoService acesso) {
        this.jdbc = jdbc;
        this.jornadas = jornadas;
        this.bloqueios = bloqueios;
        this.acesso = acesso;
    }

    @Override
    public JornadaResponse jornada(String sub, UUID membroId) {
        acesso.membroDoSalao(acesso.membroObrigatorio(sub), membroId);
        return resposta(membroId, jornadas.listarDoMembro(membroId));
    }

    @Override
    public JornadaResponse salvarJornada(String sub, UUID membroId, JornadaRequest r) {
        acesso.membroGerenciavel(sub, membroId);
        List<Faixa> faixas = r.faixas().stream()
                .sorted(Comparator.comparing(Faixa::diaSemana).thenComparing(Faixa::inicio))
                .toList();
        for (int i = 0; i < faixas.size(); i++) {
            Faixa f = faixas.get(i);
            if (!f.inicio().isBefore(f.fim())) {
                throw new RegraNegocioException("jornada_invalida",
                        "Na " + DIAS[f.diaSemana()] + ", o fim (" + f.fim() + ") precisa ser depois do início (" + f.inicio() + ").");
            }
            if (i > 0) {
                Faixa ant = faixas.get(i - 1);
                if (ant.diaSemana().equals(f.diaSemana()) && f.inicio().isBefore(ant.fim())) {
                    throw new RegraNegocioException("jornada_sobreposta",
                            "Na " + DIAS[f.diaSemana()] + ", as faixas " + ant.inicio() + "–" + ant.fim()
                                    + " e " + f.inicio() + "–" + f.fim() + " se sobrepõem.");
                }
            }
        }
        List<JornadaIntervaloEntity> entidades = faixas.stream()
                .map(f -> JornadaIntervaloEntity.builder().diaSemana(f.diaSemana()).inicio(f.inicio()).fim(f.fim()).build())
                .toList();
        jdbc.inTransaction(c -> {
            jornadas.substituir(c, membroId, entidades);
            return null;
        });
        log.info("[JORNADA_SVC] Jornada salva membro={} faixas={}", membroId, faixas.size());
        return resposta(membroId, jornadas.listarDoMembro(membroId));
    }

    @Override
    public List<BloqueioResponse> bloqueios(String sub, UUID membroId, LocalDate de, LocalDate ate) {
        acesso.membroDoSalao(acesso.membroObrigatorio(sub), membroId);
        LocalDate inicio = de != null ? de : LocalDate.now().minusDays(1);
        LocalDate fim = ate != null ? ate : inicio.plusDays(90);
        return bloqueios.listarDoMembro(membroId, inicio.atStartOfDay(), fim.plusDays(1).atStartOfDay())
                .stream().map(BloqueioResponse::de).toList();
    }

    @Override
    public BloqueioResponse criarBloqueio(String sub, UUID membroId, BloqueioRequest r) {
        acesso.membroGerenciavel(sub, membroId);
        if (!r.inicio().isBefore(r.fim())) {
            throw new RegraNegocioException("bloqueio_invalido", "O fim do bloqueio precisa ser depois do início.");
        }
        BloqueioEntity b = bloqueios.inserir(BloqueioEntity.builder()
                .membroId(membroId).tipo(r.tipo() == null ? "OUTRO" : r.tipo())
                .inicio(r.inicio()).fim(r.fim()).motivo(r.motivo()).criadoPorSub(sub).build());
        return BloqueioResponse.de(b);
    }

    @Override
    public void apagarBloqueio(String sub, UUID bloqueioId) {
        BloqueioEntity b = bloqueios.buscar(bloqueioId);
        if (b == null) {
            throw new NaoEncontradoException("Bloqueio não encontrado.");
        }
        // membroGerenciavel garante que o bloqueio é do mesmo salão e que quem chama pode mexer.
        acesso.membroGerenciavel(sub, b.getMembroId());
        bloqueios.apagar(bloqueioId);
    }

    private static JornadaResponse resposta(UUID membroId, List<JornadaIntervaloEntity> lista) {
        return new JornadaResponse(membroId,
                lista.stream().map(j -> new Faixa(j.getDiaSemana(), j.getInicio(), j.getFim())).toList());
    }
}
