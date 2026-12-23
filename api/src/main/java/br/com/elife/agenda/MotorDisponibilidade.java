package br.com.elife.agenda;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Calcula os horários livres de um profissional num dia. Função pura (sem banco), testada isoladamente.
 *
 * <p>Um início t é válido quando:
 * <ul>
 *   <li>o atendimento [t, t + duração] cabe inteiro numa faixa da jornada do dia;</li>
 *   <li>a ocupação [t, t + duração + intervalo de limpeza] não cruza nenhum período ocupado
 *       (agendamentos ativos, já com a limpeza deles, e bloqueios);</li>
 *   <li>t não é antes de {@code inicioMinimo} (agora + antecedência mínima).</li>
 * </ul>
 * Os inícios andam de {@code passoMin} em {@code passoMin} minutos a partir do começo de cada faixa.
 */
public final class MotorDisponibilidade {

    public record Faixa(LocalTime inicio, LocalTime fim) {
    }

    public record Periodo(LocalDateTime inicio, LocalDateTime fim) {
        boolean cruza(LocalDateTime i, LocalDateTime f) {
            return inicio.isBefore(f) && i.isBefore(fim);
        }
    }

    private MotorDisponibilidade() {
    }

    public static List<LocalTime> horariosLivres(LocalDate dia, List<Faixa> faixasDoDia, List<Periodo> ocupados,
                                                 int duracaoMin, int intervaloMin, LocalDateTime inicioMinimo,
                                                 int passoMin) {
        List<LocalTime> livres = new ArrayList<>();
        for (Faixa faixa : faixasDoDia) {
            LocalDateTime fimFaixa = dia.atTime(faixa.fim());
            for (LocalDateTime t = dia.atTime(faixa.inicio()); ; t = t.plusMinutes(passoMin)) {
                LocalDateTime fimAtendimento = t.plusMinutes(duracaoMin);
                if (fimAtendimento.isAfter(fimFaixa) || !t.toLocalDate().equals(dia)) break;
                if (inicioMinimo != null && t.isBefore(inicioMinimo)) continue;
                LocalDateTime fimOcupado = fimAtendimento.plusMinutes(intervaloMin);
                final LocalDateTime ini = t;
                if (ocupados.stream().noneMatch(o -> o.cruza(ini, fimOcupado))) {
                    livres.add(t.toLocalTime());
                }
            }
        }
        return livres;
    }

    /** O atendimento [inicio, inicio + duração] cabe em alguma faixa da jornada? */
    public static boolean dentroDaJornada(LocalDateTime inicio, int duracaoMin, List<Faixa> faixasDoDia) {
        LocalDateTime fim = inicio.plusMinutes(duracaoMin);
        if (!fim.toLocalDate().equals(inicio.toLocalDate()) && !fim.toLocalTime().equals(LocalTime.MIDNIGHT)) {
            return false;
        }
        LocalDate dia = inicio.toLocalDate();
        return faixasDoDia.stream().anyMatch(f ->
                !inicio.isBefore(dia.atTime(f.inicio())) && !fim.isAfter(dia.atTime(f.fim())));
    }
}
