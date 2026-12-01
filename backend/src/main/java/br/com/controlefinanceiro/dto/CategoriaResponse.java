package br.com.controlefinanceiro.dto;

import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;

public record CategoriaResponse(Long id, String nome, TipoMovimentacao tipo, String descricao) {

    public static CategoriaResponse de(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNome(), categoria.getTipo(),
                categoria.getDescricao());
    }
}
