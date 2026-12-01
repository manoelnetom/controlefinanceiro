package br.com.controlefinanceiro.dto;

import java.math.BigDecimal;

/** analisado − referência e a variação percentual ({@code null} = sem base de comparação). */
public record Diferenca(BigDecimal absoluta, BigDecimal percentual) {
}
