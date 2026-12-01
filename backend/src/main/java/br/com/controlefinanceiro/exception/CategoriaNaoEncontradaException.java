package br.com.controlefinanceiro.exception;

import org.springframework.http.HttpStatus;

public class CategoriaNaoEncontradaException extends RegraNegocioException {

    public CategoriaNaoEncontradaException(Long id) {
        super(HttpStatus.NOT_FOUND, "CATEGORIA_NAO_ENCONTRADA", "Categoria não encontrada",
                "Categoria com identificador " + id + " não encontrada.");
    }
}
