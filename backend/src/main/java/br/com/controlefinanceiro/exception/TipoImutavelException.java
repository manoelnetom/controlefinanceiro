package br.com.controlefinanceiro.exception;

import org.springframework.http.HttpStatus;

public class TipoImutavelException extends RegraNegocioException {

    public TipoImutavelException() {
        super(HttpStatus.BAD_REQUEST, "TIPO_IMUTAVEL", "Tipo imutável",
                "O tipo da categoria não pode ser alterado após a criação.");
    }
}
