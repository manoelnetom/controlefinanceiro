package br.com.controlefinanceiro.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Resumo do período; datas nulas significam período sem limite (FR-012). */
public record ResumoFinanceiroResponse(LocalDate dataInicio, LocalDate dataFim, BigDecimal totalReceitas,
                                       BigDecimal totalDespesas, BigDecimal saldo) {
}
