package br.com.elife.dto.response;

import br.com.elife.entity.ServicoEntity;

import java.util.UUID;

public record ServicoResponse(UUID id, UUID membroId, String nome, String categoria, String descricao,
                              int duracaoMin, int intervaloMin, int precoCentavos, boolean ativo,
                              Integer retornoDias) {
    public static ServicoResponse de(ServicoEntity s) {
        return new ServicoResponse(s.getId(), s.getMembroId(), s.getNome(), s.getCategoria(), s.getDescricao(),
                s.getDuracaoMin(), s.getIntervaloMin(), s.getPrecoCentavos(), Boolean.TRUE.equals(s.getAtivo()), s.getRetornoDias());
    }
}
