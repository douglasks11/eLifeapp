package br.com.elife.entity;

import java.util.UUID;

public record UsuarioEntity(UUID id, String sub, String nome, String email, boolean sistemaAdmin, boolean excluido,
                            String fotoKey) {
}
