package br.com.elife.dto.response;

import java.util.List;
import java.util.UUID;

/**
 * Lista pronta de clientes para chamar. A mensagem usa {nome}, {salao}, {link} e {servico},
 * trocados pela web antes de abrir o WhatsApp.
 */
public record SegmentoResponse(String chave, String titulo, String descricao, String mensagem, List<Item> clientes) {

    public record Item(UUID id, String nome, String telefone, boolean aceitaMensagens, String motivo, String servico,
                       String fotoUrl) {
    }
}
