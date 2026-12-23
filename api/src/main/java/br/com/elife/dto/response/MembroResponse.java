package br.com.elife.dto.response;

import br.com.elife.entity.MembroEntity;

import java.util.UUID;

public record MembroResponse(UUID id, String nome, String email, String papel, boolean atende, boolean euMesmo,
                             String fotoUrl, String bio) {
    public static MembroResponse de(MembroEntity m, String subAtual, String fotoUrl) {
        return new MembroResponse(m.getId(), m.getNome(), m.getEmail(), m.getPapel(),
                Boolean.TRUE.equals(m.getAtende()), m.getUsuarioSub().equals(subAtual), fotoUrl, m.getBio());
    }
}
