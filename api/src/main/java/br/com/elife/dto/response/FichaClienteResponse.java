package br.com.elife.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record FichaClienteResponse(ClienteResumoResponse resumo, String observacoes, String comoConheceu,
                                   String cuidados, OffsetDateTime cuidadosConsentidoEm, Retorno retorno,
                                   List<Historico> historico, List<Nota> notas) {

    public record Retorno(String servicoNome, LocalDate previstoEm) {
    }

    public record Historico(UUID id, LocalDateTime inicio, String servicoNome, String profissional, int precoCentavos,
                            String status, String origem) {
    }

    public record Nota(UUID id, String autorNome, String texto, OffsetDateTime criadoEm, boolean podeApagar) {
    }
}
