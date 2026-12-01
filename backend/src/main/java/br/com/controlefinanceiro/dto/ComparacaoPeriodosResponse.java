package br.com.controlefinanceiro.dto;

/** Comparação entre o período analisado e o de referência, com os mesmos filtros (RF05). */
public record ComparacaoPeriodosResponse(ResumoRelatorioResponse analisado, ResumoRelatorioResponse referencia,
                                         Diferenca receitas, Diferenca despesas, Diferenca saldo) {
}
