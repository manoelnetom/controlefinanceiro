package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import br.com.controlefinanceiro.dto.CategoriaRelatorio;
import br.com.controlefinanceiro.dto.CategoriasRelatorioResponse;
import br.com.controlefinanceiro.dto.FiltroRelatorio;
import br.com.controlefinanceiro.dto.TotalCategoriaTipo;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.repository.CategoriaRepository;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import br.com.controlefinanceiro.repository.RelatorioRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RelatorioServiceCategoriasTest {

    private static final FiltroRelatorio NOVEMBRO =
            new FiltroRelatorio(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), null, null);

    @Mock
    private RelatorioRepository relatorioRepository;

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    private RelatorioService relatorioService;

    @BeforeEach
    void criar() {
        relatorioService = new RelatorioService(relatorioRepository, movimentacaoRepository, categoriaRepository);
    }

    private static TotalCategoriaTipo linha(long id, String nome, TipoMovimentacao tipo, String total, long qtd) {
        return new TotalCategoriaTipo(id, nome, tipo, new BigDecimal(total), qtd);
    }

    @Test
    void separaPorTipoMantendoOrdemEPercentuais() {
        when(relatorioRepository.totaisPorCategoria(any())).thenReturn(List.of(
                linha(1, "Salário", TipoMovimentacao.RECEITA, "5000.00", 1),
                linha(2, "Moradia", TipoMovimentacao.DESPESA, "1200.00", 1),
                linha(3, "Freelance", TipoMovimentacao.RECEITA, "800.50", 1),
                linha(4, "Alimentação", TipoMovimentacao.DESPESA, "350.75", 2)));

        CategoriasRelatorioResponse resposta = relatorioService.categorias(NOVEMBRO);

        assertThat(resposta.despesas()).containsExactly(
                new CategoriaRelatorio(2L, "Moradia", new BigDecimal("1200.00"), 1, new BigDecimal("77.4")),
                new CategoriaRelatorio(4L, "Alimentação", new BigDecimal("350.75"), 2, new BigDecimal("22.6")));
        assertThat(resposta.receitas()).extracting(CategoriaRelatorio::percentual)
                .containsExactly(new BigDecimal("86.2"), new BigDecimal("13.8"));
        assertThat(resposta.totalDespesas()).isEqualByComparingTo("1550.75");
        assertThat(resposta.totalReceitas()).isEqualByComparingTo("5800.50");
    }

    @Test
    void trintaCategoriasSemAgruparEmOutras() {
        List<TotalCategoriaTipo> linhas = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            linhas.add(linha(i, "Categoria " + i, TipoMovimentacao.DESPESA, String.valueOf(300 - i) + ".33", 1));
        }
        when(relatorioRepository.totaisPorCategoria(any())).thenReturn(linhas);

        CategoriasRelatorioResponse resposta = relatorioService.categorias(NOVEMBRO);

        assertThat(resposta.despesas()).hasSize(30).noneMatch(c -> c.nome().equals("Outras"));
        assertThat(resposta.despesas().stream().map(CategoriaRelatorio::percentual)
                .reduce(BigDecimal.ZERO, BigDecimal::add)).isEqualByComparingTo("100.0");
        assertThat(resposta.despesas().stream().map(CategoriaRelatorio::valor).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo(resposta.totalDespesas());
    }

    @Test
    void tipoSemMovimentacoesViraListaVazia() {
        when(relatorioRepository.totaisPorCategoria(any())).thenReturn(List.of(
                linha(2, "Moradia", TipoMovimentacao.DESPESA, "1200.00", 1)));

        CategoriasRelatorioResponse resposta = relatorioService.categorias(NOVEMBRO);

        assertThat(resposta.receitas()).isEmpty();
        assertThat(resposta.totalReceitas()).isEqualByComparingTo("0");
    }
}
