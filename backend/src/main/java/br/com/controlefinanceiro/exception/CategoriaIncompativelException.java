package br.com.controlefinanceiro.exception;

import br.com.controlefinanceiro.model.TipoMovimentacao;
import org.springframework.http.HttpStatus;

/** RN05/RN06: o tipo da movimentação deve ser igual ao tipo da categoria. */
public class CategoriaIncompativelException extends RegraNegocioException {

    public CategoriaIncompativelException(String nomeCategoria, TipoMovimentacao tipoCategoria,
                                          TipoMovimentacao tipoMovimentacao) {
        super(HttpStatus.BAD_REQUEST, "CATEGORIA_INCOMPATIVEL", "Categoria incompatível",
                "A categoria \"" + nomeCategoria + "\" é do tipo " + tipoCategoria
                        + " e não pode ser usada em uma movimentação do tipo " + tipoMovimentacao + ".");
    }
}
