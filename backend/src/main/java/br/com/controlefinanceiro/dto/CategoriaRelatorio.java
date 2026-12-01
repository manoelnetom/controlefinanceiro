package br.com.controlefinanceiro.dto;

import java.math.BigDecimal;

/** Uma categoria no relatório: valor, quantidade e percentual sobre o total do tipo (RF03, RF04). */
public record CategoriaRelatorio(Long categoriaId, String nome, BigDecimal valor, long quantidade,
                                 BigDecimal percentual) {
}
