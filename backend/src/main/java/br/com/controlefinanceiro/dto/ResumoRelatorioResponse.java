package br.com.controlefinanceiro.dto;

import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Resumo do período com os filtros aplicados (RF02). Totais nunca nulos; saldo = receitas − despesas. */
public record ResumoRelatorioResponse(LocalDate dataInicio, LocalDate dataFim, TipoMovimentacao tipo,
                                      Long categoriaId, BigDecimal totalReceitas, BigDecimal totalDespesas,
                                      BigDecimal saldo, long quantidadeReceitas, long quantidadeDespesas) {
}
