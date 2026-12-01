package br.com.controlefinanceiro.dto;

import java.util.List;

/** Página do detalhamento do relatório (RF06): 50 por página, com totais. */
public record PaginaMovimentacoes(List<MovimentacaoResponse> itens, int pagina, int tamanhoPagina, long totalItens,
                                  int totalPaginas) {
}
