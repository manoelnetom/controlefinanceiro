package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.controlefinanceiro.dto.ComparacaoPeriodosResponse;
import br.com.controlefinanceiro.dto.FiltroRelatorio;
import br.com.controlefinanceiro.dto.ResumoRelatorioResponse;
import br.com.controlefinanceiro.exception.ReferenciaIncompletaException;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ComparacaoServiceTest {

    private static final LocalDate INICIO = LocalDate.of(2026, 11, 1);
    private static final LocalDate FIM = LocalDate.of(2026, 11, 30);

    @Mock
    private RelatorioService relatorioService;

    private ComparacaoService comparacaoService;

    @BeforeEach
    void criar() {
        comparacaoService = new ComparacaoService(relatorioService);
    }

    private static ResumoRelatorioResponse resumo(FiltroRelatorio filtro, String receitas, String despesas) {
        BigDecimal r = new BigDecimal(receitas);
        BigDecimal d = new BigDecimal(despesas);
        return new ResumoRelatorioResponse(filtro.dataInicio(), filtro.dataFim(), filtro.tipo(), filtro.categoriaId(),
                r, d, r.subtract(d), 1, 1);
    }

    @Test
    void sugereReferenciaEUsaOsMesmosFiltros() {
        FiltroRelatorio analisado = new FiltroRelatorio(INICIO, FIM, TipoMovimentacao.DESPESA, 7L);
        FiltroRelatorio sugerido = analisado.comPeriodo(LocalDate.of(2026, 10, 2), LocalDate.of(2026, 10, 31));
        when(relatorioService.resumo(analisado)).thenReturn(resumo(analisado, "5800.50", "1550.75"));
        when(relatorioService.resumo(sugerido)).thenReturn(resumo(sugerido, "5000.00", "1240.60"));

        ComparacaoPeriodosResponse comparacao = comparacaoService.comparar(analisado, null, null);

        verify(relatorioService).resumo(sugerido);
        assertThat(comparacao.referencia().dataInicio()).isEqualTo(LocalDate.of(2026, 10, 2));
        assertThat(comparacao.receitas().absoluta()).isEqualByComparingTo("800.50");
        assertThat(comparacao.receitas().percentual()).isEqualByComparingTo("16.0");
        assertThat(comparacao.despesas().absoluta()).isEqualByComparingTo("310.15");
        assertThat(comparacao.despesas().percentual()).isEqualByComparingTo("25.0");
        assertThat(comparacao.saldo().absoluta()).isEqualByComparingTo("490.35");
        assertThat(comparacao.saldo().percentual()).isEqualByComparingTo("13.0");
    }

    @Test
    void referenciaZeradaNaoTemBase() {
        FiltroRelatorio analisado = new FiltroRelatorio(INICIO, FIM, null, null);
        FiltroRelatorio referencia = analisado.comPeriodo(LocalDate.of(2030, 1, 1), LocalDate.of(2030, 1, 31));
        when(relatorioService.resumo(analisado)).thenReturn(resumo(analisado, "100.00", "40.00"));
        when(relatorioService.resumo(referencia)).thenReturn(resumo(referencia, "0", "0"));

        ComparacaoPeriodosResponse comparacao =
                comparacaoService.comparar(analisado, referencia.dataInicio(), referencia.dataFim());

        assertThat(comparacao.receitas().percentual()).isNull();
        assertThat(comparacao.receitas().absoluta()).isEqualByComparingTo("100.00");
        assertThat(comparacao.saldo().percentual()).isNull();
    }

    @Test
    void ambosOsPeriodosZeradosNaoTemBaseEDiferencaZero() {
        FiltroRelatorio analisado = new FiltroRelatorio(INICIO, FIM, null, null);
        FiltroRelatorio referencia = analisado.comPeriodo(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
        when(relatorioService.resumo(analisado)).thenReturn(resumo(analisado, "0.00", "0.00"));
        when(relatorioService.resumo(referencia)).thenReturn(resumo(referencia, "0.00", "0.00"));

        ComparacaoPeriodosResponse comparacao =
                comparacaoService.comparar(analisado, referencia.dataInicio(), referencia.dataFim());

        for (var diferenca : java.util.List.of(comparacao.receitas(), comparacao.despesas(), comparacao.saldo())) {
            assertThat(diferenca.absoluta()).isEqualByComparingTo("0");
            assertThat(diferenca.percentual()).isNull();
        }
    }

    @Test
    void referenciaIncompletaERecusada() {
        FiltroRelatorio analisado = new FiltroRelatorio(INICIO, FIM, null, null);
        assertThatThrownBy(() -> comparacaoService.comparar(analisado, LocalDate.of(2026, 10, 1), null))
                .isInstanceOf(ReferenciaIncompletaException.class)
                .satisfies(e -> assertThat(((ReferenciaIncompletaException) e).getErros().getFirst().campo())
                        .isEqualTo("referenciaFim"));
        assertThatThrownBy(() -> comparacaoService.comparar(analisado, null, LocalDate.of(2026, 10, 31)))
                .isInstanceOf(ReferenciaIncompletaException.class);
    }
}
