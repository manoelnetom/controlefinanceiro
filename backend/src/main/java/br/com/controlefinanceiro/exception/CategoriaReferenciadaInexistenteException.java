package br.com.controlefinanceiro.exception;

import org.springframework.http.HttpStatus;

/**
 * Categoria informada no corpo ou no filtro de uma movimentação não existe (RN04, RN07).
 * Responde 400 — o 404 fica reservado ao recurso da URL (research R8).
 */
public class CategoriaReferenciadaInexistenteException extends RegraNegocioException {

    public static final String CODIGO = "CATEGORIA_NAO_ENCONTRADA";
    public static final String TITULO = "Categoria não encontrada";

    public CategoriaReferenciadaInexistenteException(Long categoriaId) {
        super(HttpStatus.BAD_REQUEST, CODIGO, TITULO,
                "Categoria com identificador " + categoriaId + " não encontrada.");
    }
}
