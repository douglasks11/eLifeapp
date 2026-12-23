package br.com.elife.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Agendamento feito pela equipe no painel. Informe clienteId (cliente existente) ou novoCliente (cadastro rápido).
 * encaixe = true ignora a jornada, os bloqueios e conflitos com outros agendamentos.
 */
public record AgendamentoRequest(
        @NotNull(message = "Escolha o profissional") UUID membroId,
        @NotNull(message = "Escolha o serviço") UUID servicoId,
        @NotNull(message = "Escolha o horário") LocalDateTime inicio,
        UUID clienteId,
        @Valid ClienteRequest novoCliente,
        @Size(max = 500) String observacoes,
        Boolean encaixe,
        /** Código de cupom de desconto (opcional). */
        @Size(max = 20) String cupom) {
}
