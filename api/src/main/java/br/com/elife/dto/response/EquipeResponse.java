package br.com.elife.dto.response;

import java.util.List;

public record EquipeResponse(List<MembroResponse> membros, List<ConviteResponse> convitesPendentes,
                             int limiteProfissionais, int vagasRestantes) {
}
