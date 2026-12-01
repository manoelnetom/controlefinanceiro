package br.com.controlefinanceiro.dto;

import java.math.BigDecimal;
import java.time.YearMonth;

public record MesResumo(YearMonth mes, BigDecimal receitas, BigDecimal despesas, BigDecimal saldo) {
}
