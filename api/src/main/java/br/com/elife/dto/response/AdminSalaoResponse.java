package br.com.elife.dto.response;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.UUID;

public record AdminSalaoResponse(UUID id, String nome, String slug, String telefone, String cidade, String uf,
                                 OffsetDateTime criadoEm, String masterNome, String masterEmail, int profissionais,
                                 long clientes, long agendamentos30d, LocalDateTime ultimoAgendamento) {
}
