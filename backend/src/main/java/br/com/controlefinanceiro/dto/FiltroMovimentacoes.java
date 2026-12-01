package br.com.controlefinanceiro.dto;

import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.time.LocalDate;

/** Filtros opcionais e combináveis da listagem (FR-010). */
public record FiltroMovimentacoes(TipoMovimentacao tipo, Long categoriaId, LocalDate dataInicio, LocalDate dataFim) {
}
