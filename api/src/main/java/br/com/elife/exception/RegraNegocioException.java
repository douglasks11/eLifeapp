package br.com.elife.exception;

/** Regra de negócio violada (HTTP 422). O código vai para o front tratar. */
public class RegraNegocioException extends RuntimeException {
    private final String codigo;

    public RegraNegocioException(String codigo, String mensagem) {
        super(mensagem);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
