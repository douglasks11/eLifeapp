package br.com.elife.dto.response;

import java.util.List;
import java.util.UUID;

/** O que a página pública do salão mostra (sem dados internos). */
public record SalaoPublicoResponse(String nome, String slug, String publico, String telefone, String endereco,
                                   String cidade, String uf, int antecedenciaMinHoras, int antecedenciaMaxDias,
                                   List<Profissional> profissionais, Fidelidade fidelidade,
                                   String capaUrl, String fundo, String fundoUrl) {

    /** Programa de fidelidade ativo (null se não há). */
    public record Fidelidade(String nome, int visitas, String tipo, int valor) {
    }

    public record Profissional(UUID id, String nome, String fotoUrl, String bio, List<Servico> servicos) {
    }

    public record Servico(UUID id, String nome, String categoria, String descricao, int duracaoMin, int precoCentavos) {
    }
}
