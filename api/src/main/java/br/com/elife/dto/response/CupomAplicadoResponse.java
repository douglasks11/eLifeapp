package br.com.elife.dto.response;

public record CupomAplicadoResponse(String codigo, String descricao, int precoOriginalCentavos, int descontoCentavos, int precoFinalCentavos) {
}
