package br.com.elife.dto.response;

import br.com.elife.entity.AgendamentoEntity;

import java.time.LocalDateTime;
import java.util.UUID;

public record AgendamentoResponse(UUID id, UUID membroId, String membroNome, UUID clienteId, String clienteNome,
                                  String clienteTelefone, UUID servicoId, String servicoNome, int duracaoMin,
                                  int precoCentavos, LocalDateTime inicio, LocalDateTime fim, LocalDateTime fimOcupado,
                                  String status, String origem, boolean encaixe, String observacoes,
                                  int descontoCentavos, String cupomCodigo) {
    public static AgendamentoResponse de(AgendamentoEntity a) {
        return new AgendamentoResponse(a.getId(), a.getMembroId(), a.getMembroNome(), a.getClienteId(), a.getClienteNome(),
                a.getClienteTelefone(), a.getServicoId(), a.getServicoNome(), a.getDuracaoMin(), a.getPrecoCentavos(),
                a.getInicio(), a.getFim(), a.getFimOcupado(), a.getStatus(), a.getOrigem(),
                Boolean.TRUE.equals(a.getEncaixe()), a.getObservacoes(),
                a.getDescontoCentavos() == null ? 0 : a.getDescontoCentavos(), a.getCupomCodigo());
    }
}
