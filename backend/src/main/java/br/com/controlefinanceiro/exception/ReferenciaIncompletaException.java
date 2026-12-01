package br.com.controlefinanceiro.exception;

import br.com.controlefinanceiro.exception.GlobalExceptionHandler.ErroCampo;
import java.util.List;
import org.springframework.http.HttpStatus;

/** Só uma das datas do período de referência foi informada (comparação — 004, research R9). */
public class ReferenciaIncompletaException extends RegraNegocioException {

    public static final String MENSAGEM = "Informe as duas datas do período de referência.";

    public ReferenciaIncompletaException(String campoAusente) {
        super(HttpStatus.BAD_REQUEST, "VALIDACAO", "Dados inválidos", MENSAGEM,
                List.of(new ErroCampo(campoAusente, MENSAGEM)));
    }
}
