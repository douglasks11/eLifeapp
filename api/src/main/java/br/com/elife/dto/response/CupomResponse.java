package br.com.elife.dto.response;

import br.com.elife.entity.CupomEntity;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** situacao: ATIVO, PAUSADO, PROGRAMADO (ainda não começou), VENCIDO ou ESGOTADO. */
public record CupomResponse(UUID id, String codigo, String descricao, String tipo, int valor, LocalDate validoDe, LocalDate validoAte,
                            Integer limiteUsos, Integer limitePorCliente, Integer minimoCentavos, List<String> categorias,
                            List<Integer> diasSemana, boolean soPrimeiraVisita, String cor, boolean ativo, String origem,
                            int usos, long descontoTotalCentavos, String situacao) {

    public static CupomResponse de(CupomEntity c, LocalDate hoje) {
        return new CupomResponse(c.getId(), c.getCodigo(), c.getDescricao(), c.getTipo(), c.getValor(), c.getValidoDe(), c.getValidoAte(),
                c.getLimiteUsos(), c.getLimitePorCliente(), c.getMinimoCentavos(), c.getCategorias(), c.getDiasSemana(),
                Boolean.TRUE.equals(c.getSoPrimeiraVisita()), c.getCor(), Boolean.TRUE.equals(c.getAtivo()), c.getOrigem(),
                c.getUsos(), c.getDescontoTotalCentavos(), situacao(c, hoje));
    }

    public static String situacao(CupomEntity c, LocalDate hoje) {
        if (!Boolean.TRUE.equals(c.getAtivo())) return "PAUSADO";
        if (c.getValidoAte() != null && c.getValidoAte().isBefore(hoje)) return "VENCIDO";
        if (c.getLimiteUsos() != null && c.getUsos() >= c.getLimiteUsos()) return "ESGOTADO";
        if (c.getValidoDe() != null && c.getValidoDe().isAfter(hoje)) return "PROGRAMADO";
        return "ATIVO";
    }
}
