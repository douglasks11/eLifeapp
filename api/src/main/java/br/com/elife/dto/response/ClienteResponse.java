package br.com.elife.dto.response;

import br.com.elife.entity.ClienteEntity;

import java.util.UUID;

public record ClienteResponse(UUID id, String nome, String telefone, String email, String observacoes) {
    public static ClienteResponse de(ClienteEntity c) {
        return new ClienteResponse(c.getId(), c.getNome(), c.getTelefone(), c.getEmail(), c.getObservacoes());
    }
}
