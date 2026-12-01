package br.com.controlefinanceiro.exception;

import org.springframework.http.HttpStatus;

/** Base das violações de regra de negócio, convertidas em Problem Details pelo handler global. */
public abstract class RegraNegocioException extends RuntimeException {

    private final HttpStatus status;
    private final String codigo;
    private final String titulo;

    protected RegraNegocioException(HttpStatus status, String codigo, String titulo, String detalhe) {
        super(detalhe);
        this.status = status;
        this.codigo = codigo;
        this.titulo = titulo;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getTitulo() {
        return titulo;
    }
}
