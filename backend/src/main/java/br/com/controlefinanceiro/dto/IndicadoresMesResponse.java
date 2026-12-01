package br.com.controlefinanceiro.dto;

import java.time.YearMonth;

public record IndicadoresMesResponse(YearMonth mes, IndicadorResponse receitas, IndicadorResponse despesas,
                                     IndicadorSaldoResponse saldo) {
}
