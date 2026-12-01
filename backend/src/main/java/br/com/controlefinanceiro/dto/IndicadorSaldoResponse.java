package br.com.controlefinanceiro.dto;

import java.math.BigDecimal;

/** Saldo do mês comparado ao anterior pela diferença em reais (nunca percentual). */
public record IndicadorSaldoResponse(BigDecimal atual, BigDecimal anterior, BigDecimal diferenca,
                                     Tendencia tendencia, Boolean favoravel) {
}
