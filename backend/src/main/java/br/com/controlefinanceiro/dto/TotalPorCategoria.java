package br.com.controlefinanceiro.dto;

import java.math.BigDecimal;

/** Projeção: total de despesas de uma categoria no período (research R5 da 003). */
public record TotalPorCategoria(Long categoriaId, String nome, BigDecimal total) {
}
