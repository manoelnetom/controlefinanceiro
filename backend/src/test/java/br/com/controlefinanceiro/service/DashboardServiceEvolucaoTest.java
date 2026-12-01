package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import br.com.controlefinanceiro.dto.EvolucaoMensalResponse;
import br.com.controlefinanceiro.dto.MesResumo;
import br.com.controlefinanceiro.dto.TotalMensalPorTipo;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DashboardServiceEvolucaoTest {

    @Mock
    private ResumoFinanceiroService resumoFinanceiroService;

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    private DashboardService dashboardService;

    @BeforeEach
    void criar() {
        dashboardService = new DashboardService(resumoFinanceiroService, movimentacaoRepository,
                Clock.fixed(Instant.parse("2026-11-15T12:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void seisMesesEmOrdemComZerosNosMesesVazios() {
        when(movimentacaoRepository.totaisMensaisPorTipo(LocalDate.of(2026, 6, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(List.of(
                        new TotalMensalPorTipo(2026, 11, TipoMovimentacao.RECEITA, new BigDecimal("5800.50")),
                        new TotalMensalPorTipo(2026, 11, TipoMovimentacao.DESPESA, new BigDecimal("1550.75")),
                        new TotalMensalPorTipo(2026, 6, TipoMovimentacao.RECEITA, new BigDecimal("4000.00"))));

        EvolucaoMensalResponse evolucao = dashboardService.evolucao(YearMonth.of(2026, 11));

        assertThat(evolucao.mesFinal()).isEqualTo(YearMonth.of(2026, 11));
        assertThat(evolucao.meses()).extracting(MesResumo::mes).containsExactly(
                YearMonth.of(2026, 6), YearMonth.of(2026, 7), YearMonth.of(2026, 8),
                YearMonth.of(2026, 9), YearMonth.of(2026, 10), YearMonth.of(2026, 11));
        MesResumo julho = evolucao.meses().get(1);
        assertThat(julho.receitas()).isEqualByComparingTo("0");
        assertThat(julho.despesas()).isEqualByComparingTo("0");
        assertThat(julho.saldo()).isEqualByComparingTo("0");
        MesResumo junho = evolucao.meses().get(0);
        assertThat(junho.receitas()).isEqualByComparingTo("4000.00");
        assertThat(junho.saldo()).isEqualByComparingTo("4000.00");
        MesResumo novembro = evolucao.meses().get(5);
        assertThat(novembro.saldo()).isEqualByComparingTo("4249.75");
    }

    @Test
    void janelaAtravessaOAno() {
        when(movimentacaoRepository.totaisMensaisPorTipo(LocalDate.of(2025, 10, 1), LocalDate.of(2026, 3, 31)))
                .thenReturn(List.of());

        EvolucaoMensalResponse evolucao = dashboardService.evolucao(YearMonth.of(2026, 3));

        assertThat(evolucao.meses()).extracting(MesResumo::mes)
                .containsExactly(YearMonth.of(2025, 10), YearMonth.of(2025, 11), YearMonth.of(2025, 12),
                        YearMonth.of(2026, 1), YearMonth.of(2026, 2), YearMonth.of(2026, 3));
    }
}
