package br.com.controlefinanceiro.dto;

import br.com.controlefinanceiro.model.Movimentacao;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.math.BigDecimal;
import java.time.LocalDate;

public record MovimentacaoResponse(Long id, String descricao, BigDecimal valor, LocalDate data,
                                   TipoMovimentacao tipo, Long categoriaId, String categoriaNome) {

    public static MovimentacaoResponse de(Movimentacao movimentacao) {
        return new MovimentacaoResponse(movimentacao.getId(), movimentacao.getDescricao(), movimentacao.getValor(),
                movimentacao.getData(), movimentacao.getTipo(), movimentacao.getCategoria().getId(),
                movimentacao.getCategoria().getNome());
    }
}
