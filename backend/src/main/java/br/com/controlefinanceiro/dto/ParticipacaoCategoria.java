package br.com.controlefinanceiro.dto;

import java.math.BigDecimal;

/** Participação de uma categoria nas despesas; {@code categoriaId} nulo no item "Outras". */
public record ParticipacaoCategoria(Long categoriaId, String nome, BigDecimal valor, BigDecimal percentual,
                                    int quantidadeAgrupada) {
}
