package br.com.controlefinanceiro.exception;

import org.springframework.http.HttpStatus;

public class PeriodoInvalidoException extends RegraNegocioException {

    public PeriodoInvalidoException() {
        super(HttpStatus.BAD_REQUEST, "PERIODO_INVALIDO", "Período inválido",
                "A data inicial deve ser anterior ou igual à data final.");
    }
}
