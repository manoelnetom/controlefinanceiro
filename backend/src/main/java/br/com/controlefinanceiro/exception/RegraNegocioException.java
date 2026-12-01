package br.com.controlefinanceiro.exception;

import br.com.controlefinanceiro.exception.GlobalExceptionHandler.ErroCampo;
import java.util.List;
import org.springframework.http.HttpStatus;

/** Base das violações de regra de negócio, convertidas em Problem Details pelo handler global. */
public abstract class RegraNegocioException extends RuntimeException {

    private final HttpStatus status;
    private final String codigo;
    private final String titulo;
    private final List<ErroCampo> erros;

    protected RegraNegocioException(HttpStatus status, String codigo, String titulo, String detalhe) {
        this(status, codigo, titulo, detalhe, List.of());
    }

    /** Com erros de campo, incluídos na resposta como {@code erros[]} (ex.: referência incompleta — 004). */
    protected RegraNegocioException(HttpStatus status, String codigo, String titulo, String detalhe,
                                    List<ErroCampo> erros) {
        super(detalhe);
        this.status = status;
        this.codigo = codigo;
        this.titulo = titulo;
        this.erros = List.copyOf(erros);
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

    public List<ErroCampo> getErros() {
        return erros;
    }
}
