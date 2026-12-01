package br.com.controlefinanceiro.dto;

import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.math.BigDecimal;

/** Projeção: soma e quantidade por categoria e tipo (consulta agregada dos relatórios). */
public record TotalCategoriaTipo(Long categoriaId, String nome, TipoMovimentacao tipo, BigDecimal total,
                                 Long quantidade) {
}
