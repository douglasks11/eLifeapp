package br.com.elife;

import br.com.elife.agenda.MotorDisponibilidade;
import br.com.elife.agenda.MotorDisponibilidade.Faixa;
import br.com.elife.agenda.MotorDisponibilidade.Periodo;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MotorDisponibilidadeTest {

    static final LocalDate DIA = LocalDate.of(2027, 3, 2);
    static final List<Faixa> JORNADA = List.of(
            new Faixa(LocalTime.of(9, 0), LocalTime.of(12, 0)),
            new Faixa(LocalTime.of(13, 0), LocalTime.of(18, 0)));

    static LocalTime h(String s) {
        return LocalTime.parse(s);
    }

    @Test
    void respeitaPausaFimDaFaixaEOcupacaoComLimpeza() {
        // Agendamento existente das 10:00 às 10:40 (já com a limpeza dele).
        List<Periodo> ocupados = List.of(new Periodo(DIA.atTime(10, 0), DIA.atTime(10, 40)));
        List<LocalTime> livres = MotorDisponibilidade.horariosLivres(DIA, JORNADA, ocupados, 30, 10, null, 15);

        assertTrue(livres.contains(h("09:15")), "09:15–09:55 cabe antes do agendamento");
        assertFalse(livres.contains(h("09:30")), "09:30 + 30 + 10 de limpeza invade as 10:00");
        assertFalse(livres.contains(h("10:30")), "ainda dentro do agendamento existente");
        assertTrue(livres.contains(h("10:45")));
        assertTrue(livres.contains(h("11:30")), "atendimento termina exatamente às 12:00");
        assertFalse(livres.contains(h("11:45")), "passaria do fim da faixa");
        assertFalse(livres.contains(h("12:00")), "pausa do almoço");
        assertEquals(h("13:00"), livres.stream().filter(t -> t.isAfter(h("12:00"))).findFirst().orElseThrow());
        assertEquals(h("17:30"), livres.get(livres.size() - 1));
    }

    @Test
    void bloqueioEAntecedenciaMinima() {
        List<Periodo> bloqueio = List.of(new Periodo(DIA.atTime(14, 0), DIA.atTime(18, 0)));
        // Às 13:20 com antecedência: 13:15 já passou; 13:30 + 30 = 14:00 cabe; 13:45 invade o bloqueio.
        List<LocalTime> livres = MotorDisponibilidade.horariosLivres(DIA, JORNADA, bloqueio, 30, 0,
                DIA.atTime(13, 20), 15);
        assertEquals(List.of(h("13:30")), livres.stream().filter(t -> t.isAfter(h("12:00"))).toList());
        // 45 min não cabe em lugar nenhum da tarde.
        assertTrue(MotorDisponibilidade.horariosLivres(DIA, JORNADA, bloqueio, 45, 0, DIA.atTime(13, 20), 15)
                .stream().noneMatch(t -> t.isAfter(h("12:00"))));
    }

    @Test
    void diaSemJornadaNaoTemHorario() {
        assertTrue(MotorDisponibilidade.horariosLivres(DIA, List.of(), List.of(), 30, 0, null, 15).isEmpty());
    }

    @Test
    void dentroDaJornada() {
        assertTrue(MotorDisponibilidade.dentroDaJornada(DIA.atTime(9, 0), 180, JORNADA));
        assertFalse(MotorDisponibilidade.dentroDaJornada(DIA.atTime(11, 30), 60, JORNADA), "atravessa o almoço");
        assertFalse(MotorDisponibilidade.dentroDaJornada(DIA.atTime(18, 0), 30, JORNADA));
    }
}
