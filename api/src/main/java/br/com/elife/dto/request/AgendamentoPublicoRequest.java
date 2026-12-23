package br.com.elife.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

/** Agendamento feito pelo próprio cliente no link do salão. */
public record AgendamentoPublicoRequest(
        @NotNull(message = "Escolha o serviço") UUID servicoId,
        @NotNull(message = "Escolha o horário") LocalDateTime inicio,
        @NotBlank(message = "Informe seu nome") @Size(max = 120) String nome,
        @NotBlank(message = "Informe seu WhatsApp")
        @Pattern(regexp = "^[\\d\\s()+-]{10,20}$", message = "WhatsApp inválido. Use DDD + número.") String telefone,
        @Size(max = 500) String observacoes,
        /** Autoriza lembretes e novidades pelo WhatsApp (opt-in). */
        Boolean aceitaMensagens,
        /** Código de cupom de desconto (opcional). */
        @Size(max = 20) String cupom) {
}
