package br.com.elife.dto.response;

import java.util.UUID;

/**
 * papel null = usuário sem salão (cliente ou conta nova que ainda vai criar o salão).
 * fotoUrl é a do profissional na equipe; contaFotoUrl é a da pessoa como cliente.
 */
public record MeResponse(UsuarioResponse usuario, String papel, UUID membroId, Boolean atende, SalaoResponse salao,
                         String fotoUrl, String bio, boolean sistemaAdmin, String contaFotoUrl) {
}
