package br.com.elife.dto.response;

import br.com.elife.entity.SalaoEntity;

import java.util.UUID;
import java.util.function.UnaryOperator;

public record SalaoResponse(UUID id, String nome, String slug, String publico, String telefone,
                            String endereco, String cidade, String uf, boolean demo,
                            String fuso, int antecedenciaMinHoras, int antecedenciaMaxDias,
                            String capaUrl, String fundo, String fundoUrl) {
    public static SalaoResponse de(SalaoEntity s, UnaryOperator<String> urlLeitura) {
        return new SalaoResponse(s.getId(), s.getNome(), s.getSlug(), s.getPublico(), s.getTelefone(),
                s.getEndereco(), s.getCidade(), s.getUf(), Boolean.TRUE.equals(s.getDemo()),
                s.getFuso(), s.getAntecedenciaMinHoras(), s.getAntecedenciaMaxDias(),
                urlLeitura.apply(s.getCapaKey()), s.getFundo(), urlLeitura.apply(s.getFundoKey()));
    }
}
