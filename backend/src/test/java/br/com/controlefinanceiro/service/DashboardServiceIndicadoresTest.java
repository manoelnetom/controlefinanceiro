package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.controlefinanceiro.dto.IndicadoresMesResponse;
import br.com.controlefinanceiro.dto.ResumoFinanceiroResponse;
import br.com.controlefinanceiro.dto.Tendencia;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DashboardServiceIndicadoresTest {

    @Mock
    private ResumoFinanceiroService resumoFinanceiroService;

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    private DashboardService dashboardService;

    @BeforeEach
    void criar() {
        Clock relogio = Clock.fixed(Instant.parse("2026-11-15T12:00:00Z"), ZoneOffset.UTC);
        dashboardService = new DashboardService(resumoFinanceiroService, movimentacaoRepository, relogio);
    }

    private void totais(YearMonth mes, String receitas, String despesas) {
        BigDecimal r = new BigDecimal(receitas);
        BigDecimal d = new BigDecimal(despesas);
        when(resumoFinanceiroService.resumir(mes.atDay(1), mes.atEndOfMonth()))
                .thenReturn(new ResumoFinanceiroResponse(mes.atDay(1), mes.atEndOfMonth(), r, d, r.subtract(d)));
    }

    @Test
    void exemploDaSpecComVariacoesEFavorabilidade() {
        totais(YearMonth.of(2026, 11), "5800.50", "1550.75");
        totais(YearMonth.of(2026, 10), "5000.00", "1240.60");

        IndicadoresMesResponse indicadores = dashboardService.indicadores(YearMonth.of(2026, 11));

        assertThat(indicadores.mes()).isEqualTo(YearMonth.of(2026, 11));
        assertThat(indicadores.receitas().atual()).isEqualByComparingTo("5800.50");
        assertThat(indicadores.receitas().anterior()).isEqualByComparingTo("5000.00");
        assertThat(indicadores.receitas().variacaoPercentual()).isEqualByComparingTo("16.0");
        assertThat(indicadores.receitas().tendencia()).isEqualTo(Tendencia.ALTA);
        assertThat(indicadores.receitas().favoravel()).isTrue();
        assertThat(indicadores.despesas().variacaoPercentual()).isEqualByComparingTo("25.0");
        assertThat(indicadores.despesas().tendencia()).isEqualTo(Tendencia.ALTA);
        assertThat(indicadores.despesas().favoravel()).isFalse();
        assertThat(indicadores.saldo().atual()).isEqualByComparingTo("4249.75");
        assertThat(indicadores.saldo().anterior()).isEqualByComparingTo("3759.40");
        assertThat(indicadores.saldo().diferenca()).isEqualByComparingTo("490.35");
        assertThat(indicadores.saldo().tendencia()).isEqualTo(Tendencia.ALTA);
        assertThat(indicadores.saldo().favoravel()).isTrue();
    }

    @Test
    void semBaseDeComparacaoQuandoOMesAnteriorEhZero() {
        totais(YearMonth.of(2026, 6), "4000.00", "0");
        totais(YearMonth.of(2026, 5), "0", "0");

        IndicadoresMesResponse indicadores = dashboardService.indicadores(YearMonth.of(2026, 6));

        assertThat(indicadores.receitas().variacaoPercentual()).isNull();
        assertThat(indicadores.despesas().variacaoPercentual()).isNull();
        assertThat(indicadores.despesas().tendencia()).isEqualTo(Tendencia.ESTAVEL);
        assertThat(indicadores.despesas().favoravel()).isNull();
        assertThat(indicadores.saldo().diferenca()).isEqualByComparingTo("4000.00");
    }

    @Test
    void quedaDeDespesasEhFavoravelEQuedaDeReceitasEhDesfavoravel() {
        totais(YearMonth.of(2026, 11), "900.00", "800.00");
        totais(YearMonth.of(2026, 10), "1000.00", "1000.00");

        IndicadoresMesResponse indicadores = dashboardService.indicadores(YearMonth.of(2026, 11));

        assertThat(indicadores.despesas().tendencia()).isEqualTo(Tendencia.BAIXA);
        assertThat(indicadores.despesas().favoravel()).isTrue();
        assertThat(indicadores.despesas().variacaoPercentual()).isEqualByComparingTo("-20.0");
        assertThat(indicadores.receitas().tendencia()).isEqualTo(Tendencia.BAIXA);
        assertThat(indicadores.receitas().favoravel()).isFalse();
    }

    @Test
    void valoresIguaisSaoEstaveisENeutros() {
        totais(YearMonth.of(2026, 11), "100.00", "50.00");
        totais(YearMonth.of(2026, 10), "100.00", "50.00");

        IndicadoresMesResponse indicadores = dashboardService.indicadores(YearMonth.of(2026, 11));

        assertThat(indicadores.receitas().tendencia()).isEqualTo(Tendencia.ESTAVEL);
        assertThat(indicadores.receitas().favoravel()).isNull();
        assertThat(indicadores.receitas().variacaoPercentual()).isEqualByComparingTo("0.0");
        assertThat(indicadores.saldo().favoravel()).isNull();
    }

    @Test
    void saldoUsaApenasADiferencaMesmoComBaseNegativa() {
        totais(YearMonth.of(2026, 11), "100.00", "220.00");
        totais(YearMonth.of(2026, 10), "100.00", "300.00");

        IndicadoresMesResponse indicadores = dashboardService.indicadores(YearMonth.of(2026, 11));

        assertThat(indicadores.saldo().atual()).isEqualByComparingTo("-120.00");
        assertThat(indicadores.saldo().anterior()).isEqualByComparingTo("-200.00");
        assertThat(indicadores.saldo().diferenca()).isEqualByComparingTo("80.00");
        assertThat(indicadores.saldo().favoravel()).isTrue();
    }

    @Test
    void mesAusenteUsaOMesCorrenteDoRelogio() {
        totais(YearMonth.of(2026, 11), "0", "0");
        totais(YearMonth.of(2026, 10), "0", "0");

        assertThat(dashboardService.indicadores(null).mes()).isEqualTo(YearMonth.of(2026, 11));
        verify(resumoFinanceiroService).resumir(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
        verify(resumoFinanceiroService).resumir(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
    }

    @Test
    void janeiroComparaComDezembroDoAnoAnterior() {
        totais(YearMonth.of(2026, 1), "10.00", "0");
        totais(YearMonth.of(2025, 12), "10.00", "0");

        dashboardService.indicadores(YearMonth.of(2026, 1));

        verify(resumoFinanceiroService).resumir(LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 31));
    }

    @Test
    void arredondaMeioParaCimaComUmaCasa() {
        totais(YearMonth.of(2026, 11), "133.35", "0");
        totais(YearMonth.of(2026, 10), "100.00", "0");

        assertThat(dashboardService.indicadores(YearMonth.of(2026, 11)).receitas().variacaoPercentual())
                .isEqualByComparingTo("33.4");
    }
}
