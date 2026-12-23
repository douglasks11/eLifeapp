package br.com.elife.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** horarios no formato "HH:mm", no fuso do salão. */
public record DisponibilidadeResponse(LocalDate data, UUID membroId, UUID servicoId, List<String> horarios) {
}
