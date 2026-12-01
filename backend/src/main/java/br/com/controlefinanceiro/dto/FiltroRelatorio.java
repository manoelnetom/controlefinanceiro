package br.com.controlefinanceiro.dto;

import br.com.controlefinanceiro.model.Movimentacao;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.repository.MovimentacaoSpecifications;
import java.time.LocalDate;
import org.springframework.data.jpa.domain.Specification;

/**
 * Filtros de todos os relatórios (004, Clarification Q1). Montado pelo controller a partir de
 * parâmetros individuais (research R1); validado em {@code RelatorioService.validar}.
 */
public record FiltroRelatorio(LocalDate dataInicio, LocalDate dataFim, TipoMovimentacao tipo, Long categoriaId) {

    /** Mesmos predicados da listagem de movimentações (002). */
    public Specification<Movimentacao> especificacao() {
        return MovimentacaoSpecifications.doTipo(tipo)
                .and(MovimentacaoSpecifications.daCategoria(categoriaId))
                .and(MovimentacaoSpecifications.aPartirDe(dataInicio))
                .and(MovimentacaoSpecifications.ate(dataFim));
    }

    public FiltroRelatorio comPeriodo(LocalDate inicio, LocalDate fim) {
        return new FiltroRelatorio(inicio, fim, tipo, categoriaId);
    }
}
