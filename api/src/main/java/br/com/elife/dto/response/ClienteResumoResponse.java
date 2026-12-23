package br.com.elife.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Linha da lista de clientes do CRM. */
public record ClienteResumoResponse(UUID id, String nome, String telefone, String email, List<String> etiquetas,
                                    boolean aceitaMensagens, LocalDate dataNascimento,
                                    int visitas, long gastoCentavos, long ticketMedioCentavos,
                                    LocalDateTime primeiraVisita, LocalDateTime ultimaVisita, LocalDateTime proximo,
                                    int faltas, Integer frequenciaDias, Integer diasSemVir, String profissionalPreferido,
                                    String fotoUrl) {
}
