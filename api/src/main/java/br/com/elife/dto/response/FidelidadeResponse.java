package br.com.elife.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Configuração do programa + números (prêmios emitidos/usados e quem está perto de ganhar). */
public record FidelidadeResponse(boolean ativo, String nome, int visitas, String tipo, int valor, int validadeDias,
                                 int minimoCentavos, LocalDate contaDesde, int premiosEmitidos, int premiosUsados,
                                 List<Perto> pertos) {
    public record Perto(UUID clienteId, String nome, String telefone, int carimbos) {
    }
}
