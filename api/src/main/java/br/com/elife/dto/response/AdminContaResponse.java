package br.com.elife.dto.response;

import java.time.OffsetDateTime;
import java.util.UUID;

/** papel null = não faz parte da equipe de nenhum salão. Conta excluída vem sem nome e e-mail. */
public record AdminContaResponse(UUID id, String nome, String email, boolean sistemaAdmin, String papel, UUID salaoId,
                                 String salaoNome, long cadastrosDeCliente, OffsetDateTime criadoEm,
                                 OffsetDateTime ultimoAcesso, OffsetDateTime excluidoEm) {
}
