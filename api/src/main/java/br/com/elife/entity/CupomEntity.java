package br.com.elife.entity;

import lombok.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CupomEntity {
    public static final String PERCENTUAL = "PERCENTUAL";
    public static final String VALOR = "VALOR";
    public static final String MANUAL = "MANUAL";
    public static final String FIDELIDADE = "FIDELIDADE";

    private UUID id;
    private UUID salaoId;
    private String codigo;
    private String descricao;
    private String tipo;
    private Integer valor;
    private LocalDate validoDe;
    private LocalDate validoAte;
    private Integer limiteUsos;
    private Integer limitePorCliente;
    private Integer minimoCentavos;
    private List<String> categorias;
    private List<Integer> diasSemana;
    private Boolean soPrimeiraVisita;
    private String cor;
    private Boolean ativo;
    private String origem;
    private UUID clienteId;
    private OffsetDateTime criadoEm;

    // Estatística (consultas de lista).
    private int usos;
    private long descontoTotalCentavos;

    /** Desconto sobre um preço, nunca maior que o próprio preço. */
    public int descontoSobre(int precoCentavos) {
        int d = PERCENTUAL.equals(tipo) ? Math.round(precoCentavos * valor / 100f) : valor;
        return Math.max(0, Math.min(d, precoCentavos));
    }
}
