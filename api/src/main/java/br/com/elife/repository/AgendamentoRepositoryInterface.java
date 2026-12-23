package br.com.elife.repository;

import br.com.elife.agenda.MotorDisponibilidade.Periodo;
import br.com.elife.entity.AgendamentoEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface AgendamentoRepositoryInterface {
    AgendamentoEntity buscar(UUID id, UUID salaoId);

    AgendamentoEntity buscarPorToken(String token);

    List<AgendamentoEntity> janelaDoSalao(UUID salaoId, LocalDateTime de, LocalDateTime ate);

    List<AgendamentoEntity> doUsuario(String usuarioSub);

    /** Ocupações ativas do profissional em [de, ate), ignorando o agendamento {@code exceto} (remarcação). */
    List<Periodo> ocupados(UUID membroId, LocalDateTime de, LocalDateTime ate, UUID exceto);

    /** Lança {@link HorarioOcupadoException} se violar a restrição de conflito do banco. */
    UUID inserir(AgendamentoEntity a);

    void atualizarHorario(AgendamentoEntity a);

    void atualizarStatus(UUID id, UUID salaoId, String status);

    long futurosDoMembro(UUID membroId, LocalDateTime aPartirDe);

    /** O banco recusou por sobreposição (SQLState 23P01). */
    class HorarioOcupadoException extends RuntimeException {
        public HorarioOcupadoException() {
            super("Horário ocupado");
        }
    }
}
