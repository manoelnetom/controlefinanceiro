package br.com.controlefinanceiro.dto;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

public record DespesasPorCategoriaResponse(YearMonth mes, BigDecimal totalDespesas,
                                           List<ParticipacaoCategoria> categorias) {
}
