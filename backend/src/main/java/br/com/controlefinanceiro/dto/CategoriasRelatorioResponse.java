package br.com.controlefinanceiro.dto;

import java.math.BigDecimal;
import java.util.List;

/** Receitas e despesas por categoria, cada lista em ordem decrescente de valor (RF03, RF04). */
public record CategoriasRelatorioResponse(BigDecimal totalReceitas, BigDecimal totalDespesas,
                                          List<CategoriaRelatorio> receitas, List<CategoriaRelatorio> despesas) {
}
