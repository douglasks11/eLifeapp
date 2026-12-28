package br.com.elife.dto.response;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Uma pessoa e os salões em que ela tem cadastro. */
public record AdminClienteResponse(String nome, String telefone, boolean temConta, long visitas,
                                   LocalDateTime ultimoAgendamento, List<Salao> saloes) {
    public record Salao(UUID id, String nome, long visitas) {
    }
}
