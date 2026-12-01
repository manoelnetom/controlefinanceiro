package br.com.controlefinanceiro.dto;

import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.math.BigDecimal;

/** Projeção: total de um tipo em um mês (consulta agregada da evolução — research R3 da 003). */
public record TotalMensalPorTipo(Integer ano, Integer mes, TipoMovimentacao tipo, BigDecimal total) {
}
