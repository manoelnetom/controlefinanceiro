package br.com.controlefinanceiro.exportacao;

import br.com.controlefinanceiro.dto.CategoriaRelatorio;
import br.com.controlefinanceiro.dto.CategoriasRelatorioResponse;
import br.com.controlefinanceiro.dto.ComparacaoPeriodosResponse;
import br.com.controlefinanceiro.dto.Diferenca;
import br.com.controlefinanceiro.dto.MovimentacaoResponse;
import br.com.controlefinanceiro.dto.ResumoRelatorioResponse;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Relatório de novembro/2026 do quickstart, para os testes dos escritores. */
final class DadosDeExemplo {

    static final LocalDate INICIO = LocalDate.of(2026, 11, 1);
    static final LocalDate FIM = LocalDate.of(2026, 11, 30);
    static final LocalDateTime GERADO_EM = LocalDateTime.of(2026, 12, 1, 10, 30);

    private DadosDeExemplo() {
    }

    static ResumoRelatorioResponse resumo() {
        return new ResumoRelatorioResponse(INICIO, FIM, null, null, new BigDecimal("5800.50"),
                new BigDecimal("1550.75"), new BigDecimal("4249.75"), 2, 3);
    }

    static ResumoRelatorioResponse resumoVazio() {
        BigDecimal zero = new BigDecimal("0.00");
        return new ResumoRelatorioResponse(INICIO, FIM, null, null, zero, zero, zero, 0, 0);
    }

    static CategoriasRelatorioResponse categorias() {
        return new CategoriasRelatorioResponse(new BigDecimal("5800.50"), new BigDecimal("1550.75"),
                List.of(new CategoriaRelatorio(1L, "Salário", new BigDecimal("5000.00"), 1, new BigDecimal("86.2")),
                        new CategoriaRelatorio(2L, "Freelance", new BigDecimal("800.50"), 1, new BigDecimal("13.8"))),
                List.of(new CategoriaRelatorio(3L, "Moradia", new BigDecimal("1200.00"), 1, new BigDecimal("77.4")),
                        new CategoriaRelatorio(4L, "Alimentação", new BigDecimal("350.75"), 2,
                                new BigDecimal("22.6"))));
    }

    static CategoriasRelatorioResponse categoriasVazias() {
        return new CategoriasRelatorioResponse(new BigDecimal("0.00"), new BigDecimal("0.00"), List.of(), List.of());
    }

    static ComparacaoPeriodosResponse comparacao() {
        ResumoRelatorioResponse referencia = new ResumoRelatorioResponse(LocalDate.of(2026, 10, 2),
                LocalDate.of(2026, 10, 31), null, null, new BigDecimal("5000.00"), new BigDecimal("1240.60"),
                new BigDecimal("3759.40"), 1, 2);
        return new ComparacaoPeriodosResponse(resumo(), referencia,
                new Diferenca(new BigDecimal("800.50"), new BigDecimal("16.0")),
                new Diferenca(new BigDecimal("310.15"), new BigDecimal("25.0")),
                new Diferenca(new BigDecimal("490.35"), new BigDecimal("13.0")));
    }

    static List<MovimentacaoResponse> movimentacoes() {
        return List.of(
                mov(1, "Freela", "800.50", 20, TipoMovimentacao.RECEITA, "Freelance"),
                mov(2, "Padaria; \"café\"", "150.00", 18, TipoMovimentacao.DESPESA, "Alimentação"),
                mov(3, "Supermercado", "200.75", 10, TipoMovimentacao.DESPESA, "Alimentação"),
                mov(4, "Salário de novembro", "5000.00", 5, TipoMovimentacao.RECEITA, "Salário"),
                mov(5, "Aluguel", "1200.00", 1, TipoMovimentacao.DESPESA, "Moradia"));
    }

    static List<MovimentacaoResponse> muitasMovimentacoes(int quantidade) {
        List<MovimentacaoResponse> lista = new ArrayList<>();
        for (int i = 0; i < quantidade; i++) {
            lista.add(mov(i, "Lançamento " + i, "10.00", 1 + i % 28, TipoMovimentacao.DESPESA, "Alimentação"));
        }
        return lista;
    }

    static DadosRelatorio completo() {
        return new DadosRelatorio(resumo(), categorias(), comparacao(), movimentacoes(), "Sem filtros", GERADO_EM);
    }

    private static MovimentacaoResponse mov(long id, String descricao, String valor, int dia, TipoMovimentacao tipo,
                                            String categoria) {
        return new MovimentacaoResponse(id, descricao, new BigDecimal(valor), LocalDate.of(2026, 11, dia), tipo, id,
                categoria);
    }
}
