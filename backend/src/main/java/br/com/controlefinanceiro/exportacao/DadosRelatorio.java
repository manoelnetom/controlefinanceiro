package br.com.controlefinanceiro.exportacao;

import br.com.controlefinanceiro.dto.CategoriasRelatorioResponse;
import br.com.controlefinanceiro.dto.ComparacaoPeriodosResponse;
import br.com.controlefinanceiro.dto.MovimentacaoResponse;
import br.com.controlefinanceiro.dto.ResumoRelatorioResponse;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Dados já calculados pelos serviços que alimentam a tela (critério 10); os escritores só formatam.
 * {@code comparacao} é nula quando não há período de referência; {@code descricaoFiltros} já está
 * formatada ({@link FormatoBrasileiro#filtros}).
 */
public record DadosRelatorio(ResumoRelatorioResponse resumo, CategoriasRelatorioResponse categorias,
                             ComparacaoPeriodosResponse comparacao, List<MovimentacaoResponse> movimentacoes,
                             String descricaoFiltros, LocalDateTime geradoEm) {
}
