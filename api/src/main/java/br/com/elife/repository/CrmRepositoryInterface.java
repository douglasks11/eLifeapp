package br.com.elife.repository;

import br.com.elife.entity.ClienteNotaEntity;
import br.com.elife.entity.ClienteResumoEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface CrmRepositoryInterface {

    /** Último atendimento concluído de um serviço que tem retorno definido. */
    record Retorno(UUID clienteId, String servicoNome, LocalDateTime inicio, int retornoDias) {
    }

    record ItemHistorico(UUID id, LocalDateTime inicio, String servicoNome, int precoCentavos, String status,
                         String origem, String membroNome) {
    }

    List<ClienteResumoEntity> resumos(UUID salaoId, LocalDateTime agora);

    List<Retorno> retornos(UUID salaoId);

    List<ItemHistorico> historico(UUID clienteId, UUID salaoId);

    List<ClienteNotaEntity> notas(UUID clienteId, UUID salaoId);

    ClienteNotaEntity buscarNota(UUID id, UUID salaoId);

    ClienteNotaEntity inserirNota(ClienteNotaEntity nota);

    boolean apagarNota(UUID id, UUID salaoId);
}
