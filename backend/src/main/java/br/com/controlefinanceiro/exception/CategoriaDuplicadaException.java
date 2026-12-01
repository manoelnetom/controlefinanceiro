package br.com.controlefinanceiro.exception;

import br.com.controlefinanceiro.model.TipoMovimentacao;
import org.springframework.http.HttpStatus;

public class CategoriaDuplicadaException extends RegraNegocioException {

    public static final String CODIGO = "CATEGORIA_DUPLICADA";
    public static final String TITULO = "Categoria duplicada";

    public CategoriaDuplicadaException(String nome, TipoMovimentacao tipo) {
        super(HttpStatus.CONFLICT, CODIGO, TITULO,
                "Já existe uma categoria do tipo " + tipo + " com o nome \"" + nome.trim() + "\".");
    }
}
