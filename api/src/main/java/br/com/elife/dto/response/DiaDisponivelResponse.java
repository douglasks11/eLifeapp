package br.com.elife.dto.response;

import java.time.LocalDate;

public record DiaDisponivelResponse(LocalDate data, int livres) {
}
