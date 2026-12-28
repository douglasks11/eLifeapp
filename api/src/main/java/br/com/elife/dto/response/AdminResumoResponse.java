package br.com.elife.dto.response;

import java.util.List;

/** Números do sistema inteiro. "30d" = últimos 30 dias. problemaFotos null = armazenamento de fotos funcionando. */
public record AdminResumoResponse(Numeros numeros, List<Estado> estados, List<Mes> meses, String problemaFotos) {

    /**
     * saloesAtivos = com agendamento criado nos últimos 30 dias.
     * clientes = pessoas distintas (mesmo telefone em dois salões conta uma vez); cadastros = fichas somadas.
     */
    public record Numeros(long saloes, long saloes30d, long saloesAtivos, long clientes, long cadastros, long clientesMaisDeUmSalao,
                          long contas, long contas30d, long profissionais, long agendamentos, long agendamentos30d,
                          long peloLink30d, long faltas30d, long valorConcluido30dCentavos) {
    }

    /** uf null = salão sem estado cadastrado. */
    public record Estado(String regiao, String uf, long saloes, long clientes) {
    }

    /** mes = "2026-12". */
    public record Mes(String mes, long agendamentos, long saloes, long contas) {
    }
}
