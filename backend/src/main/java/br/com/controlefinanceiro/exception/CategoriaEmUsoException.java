package br.com.controlefinanceiro.exception;

import org.springframework.http.HttpStatus;

public class CategoriaEmUsoException extends RegraNegocioException {

    public static final String CODIGO = "CATEGORIA_EM_USO";
    public static final String TITULO = "Categoria em uso";

    public CategoriaEmUsoException(String nome) {
        super(HttpStatus.CONFLICT, CODIGO, TITULO,
                "A categoria \"" + nome + "\" possui movimentações associadas e não pode ser excluída.");
    }
}
