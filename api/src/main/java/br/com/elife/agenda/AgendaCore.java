package br.com.elife.agenda;

import br.com.elife.agenda.MotorDisponibilidade.Faixa;
import br.com.elife.agenda.MotorDisponibilidade.Periodo;
import br.com.elife.entity.AgendamentoEntity;
import br.com.elife.entity.BloqueioEntity;
import br.com.elife.entity.SalaoEntity;
import br.com.elife.entity.ServicoEntity;
import br.com.elife.exception.RegraNegocioException;
import br.com.elife.repository.AgendamentoRepositoryInterface;
import br.com.elife.repository.AgendamentoRepositoryInterface.HorarioOcupadoException;
import br.com.elife.repository.BloqueioRepositoryInterface;
import br.com.elife.repository.JornadaRepositoryInterface;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

/**
 * Regras de agenda compartilhadas pelo painel (Fase 3) e pelo link público (Fase 4):
 * horários livres, validação de um horário e gravação do agendamento.
 */
@ApplicationScoped
public class AgendaCore {

    public static final int PASSO_MIN = 15;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final JornadaRepositoryInterface jornadas;
    private final BloqueioRepositoryInterface bloqueios;
    private final AgendamentoRepositoryInterface agendamentos;

    @Inject
    public AgendaCore(JornadaRepositoryInterface jornadas, BloqueioRepositoryInterface bloqueios,
                      AgendamentoRepositoryInterface agendamentos) {
        this.jornadas = jornadas;
        this.bloqueios = bloqueios;
        this.agendamentos = agendamentos;
    }

    public static LocalDateTime agora(SalaoEntity salao) {
        return LocalDateTime.now(ZoneId.of(salao.getFuso()));
    }

    public List<Faixa> faixasDoDia(UUID membroId, LocalDate dia) {
        int dow = dia.getDayOfWeek().getValue();
        return jornadas.listarDoMembro(membroId).stream()
                .filter(j -> j.getDiaSemana() == dow)
                .map(j -> new Faixa(j.getInicio(), j.getFim()))
                .toList();
    }

    /** Agendamentos ativos + bloqueios do profissional que tocam o dia. */
    public List<Periodo> ocupadosDoDia(UUID membroId, LocalDate dia, UUID exceto) {
        LocalDateTime de = dia.atStartOfDay();
        LocalDateTime ate = dia.plusDays(1).atStartOfDay();
        List<Periodo> ocupados = new ArrayList<>(agendamentos.ocupados(membroId, de, ate, exceto));
        for (BloqueioEntity b : bloqueios.listarDoMembro(membroId, de, ate)) {
            ocupados.add(new Periodo(b.getInicio(), b.getFim()));
        }
        return ocupados;
    }

    public List<LocalTime> horariosLivres(UUID membroId, ServicoEntity servico, LocalDate dia, LocalDateTime inicioMinimo) {
        return MotorDisponibilidade.horariosLivres(dia, faixasDoDia(membroId, dia), ocupadosDoDia(membroId, dia, null),
                servico.getDuracaoMin(), servico.getIntervaloMin(), inicioMinimo, PASSO_MIN);
    }

    /**
     * Confere jornada e bloqueios (a sobreposição com outros agendamentos fica com o banco).
     * Com encaixe, nada disso é checado.
     */
    public void validarHorario(UUID membroId, String membroNome, int duracaoMin, int intervaloMin,
                               LocalDateTime inicio, boolean encaixe) {
        if (encaixe) return;
        if (!MotorDisponibilidade.dentroDaJornada(inicio, duracaoMin, faixasDoDia(membroId, inicio.toLocalDate()))) {
            throw new RegraNegocioException("fora_da_jornada",
                    "Esse horário está fora da jornada de " + membroNome + ". Marque como encaixe para agendar mesmo assim.");
        }
        LocalDateTime fimOcupado = inicio.plusMinutes(duracaoMin + intervaloMin);
        boolean bloqueado = bloqueios.listarDoMembro(membroId, inicio, fimOcupado).stream()
                .anyMatch(b -> b.getInicio().isBefore(fimOcupado) && inicio.isBefore(b.getFim()));
        if (bloqueado) {
            throw new RegraNegocioException("horario_bloqueado",
                    membroNome + " tem um bloqueio (folga, curso…) nesse horário.");
        }
    }

    public UUID gravar(AgendamentoEntity a) {
        if (a.getTokenCliente() == null) {
            byte[] b = new byte[24];
            RANDOM.nextBytes(b);
            a.setTokenCliente(Base64.getUrlEncoder().withoutPadding().encodeToString(b));
        }
        try {
            return agendamentos.inserir(a);
        } catch (HorarioOcupadoException e) {
            throw ocupado();
        }
    }

    public static RegraNegocioException ocupado() {
        return new RegraNegocioException("horario_ocupado",
                "Já existe um agendamento nesse horário. Escolha outro horário ou marque como encaixe.");
    }
}
