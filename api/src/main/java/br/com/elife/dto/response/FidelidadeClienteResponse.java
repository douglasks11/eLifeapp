package br.com.elife.dto.response;

import java.time.LocalDate;
import java.util.List;

/** Cartão do cliente: carimbos atuais e prêmios (cupons pessoais) recebidos. */
public record FidelidadeClienteResponse(boolean ativo, String nome, int visitas, int carimbos, String tipo, int valor,
                                        List<Premio> premios) {
    public record Premio(String codigo, String tipo, int valor, LocalDate validoAte, boolean usado, boolean vencido) {
    }
}
