package br.com.controlefinanceiro.exception;

import org.springframework.http.HttpStatus;

public class MovimentacaoNaoEncontradaException extends RegraNegocioException {

    public MovimentacaoNaoEncontradaException(Long id) {
        super(HttpStatus.NOT_FOUND, "MOVIMENTACAO_NAO_ENCONTRADA", "Movimentação não encontrada",
                "Movimentação com identificador " + id + " não encontrada.");
    }
}
