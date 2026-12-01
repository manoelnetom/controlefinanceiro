package br.com.controlefinanceiro.dto;

import java.math.BigDecimal;

/**
 * Receitas ou despesas do mês comparadas ao mês anterior. {@code variacaoPercentual} é nulo quando
 * o mês anterior é zero (sem base de comparação); {@code favoravel} é nulo quando estável.
 */
public record IndicadorResponse(BigDecimal atual, BigDecimal anterior, BigDecimal variacaoPercentual,
                                Tendencia tendencia, Boolean favoravel) {
}
