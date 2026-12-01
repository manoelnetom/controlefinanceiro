package br.com.controlefinanceiro.exception;

import org.springframework.http.HttpStatus;

public class SecaoInvalidaException extends RegraNegocioException {

    public SecaoInvalidaException() {
        super(HttpStatus.BAD_REQUEST, "REQUISICAO_INVALIDA", "Requisição inválida",
                "Seção inválida. Valores aceitos: resumo, categorias, movimentacoes.");
    }
}
