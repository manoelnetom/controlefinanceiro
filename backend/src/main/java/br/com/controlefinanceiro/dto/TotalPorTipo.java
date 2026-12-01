package br.com.controlefinanceiro.dto;

import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.math.BigDecimal;

/** Projeção: soma e quantidade de movimentações de um tipo (consulta agregada dos relatórios). */
public record TotalPorTipo(TipoMovimentacao tipo, BigDecimal total, Long quantidade) {
}
