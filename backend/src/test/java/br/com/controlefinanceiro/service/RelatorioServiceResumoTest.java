package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import br.com.controlefinanceiro.dto.FiltroRelatorio;
import br.com.controlefinanceiro.dto.ResumoRelatorioResponse;
import br.com.controlefinanceiro.dto.TotalPorTipo;
import br.com.controlefinanceiro.exception.CategoriaReferenciadaInexistenteException;
import br.com.controlefinanceiro.exception.PeriodoInvalidoException;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.repository.CategoriaRepository;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import br.com.controlefinanceiro.repository.RelatorioRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RelatorioServiceResumoTest {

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

    @Test
    void totaisSaldoEQuantidades() {
        when(relatorioRepository.totaisPorTipo(any())).thenReturn(List.of(
                new TotalPorTipo(TipoMovimentacao.RECEITA, new BigDecimal("800.50"), 1L),
                new TotalPorTipo(TipoMovimentacao.DESPESA, new BigDecimal("1550.75"), 2L)));

        ResumoRelatorioResponse resumo = relatorioService.resumo(NOVEMBRO);

        assertThat(resumo.totalReceitas()).isEqualByComparingTo("800.50");
        assertThat(resumo.totalDespesas()).isEqualByComparingTo("1550.75");
        assertThat(resumo.saldo()).isEqualByComparingTo("-750.25");
        assertThat(resumo.quantidadeReceitas()).isEqualTo(1);
        assertThat(resumo.quantidadeDespesas()).isEqualTo(2);
        assertThat(resumo.dataInicio()).isEqualTo(NOVEMBRO.dataInicio());
    }

    @Test
    void tipoAusenteVemZerado() {
        when(relatorioRepository.totaisPorTipo(any())).thenReturn(List.of(
                new TotalPorTipo(TipoMovimentacao.DESPESA, new BigDecimal("100.00"), 3L)));

        ResumoRelatorioResponse resumo = relatorioService.resumo(NOVEMBRO);

        assertThat(resumo.totalReceitas()).isEqualByComparingTo("0");
        assertThat(resumo.quantidadeReceitas()).isZero();
        assertThat(resumo.saldo()).isEqualByComparingTo("-100.00");
    }

    @Test
    void periodoSemMovimentacoes() {
        when(relatorioRepository.totaisPorTipo(any())).thenReturn(List.of());

        ResumoRelatorioResponse resumo = relatorioService.resumo(NOVEMBRO);

        assertThat(resumo.totalReceitas()).isEqualByComparingTo("0");
        assertThat(resumo.totalDespesas()).isEqualByComparingTo("0");
        assertThat(resumo.saldo()).isEqualByComparingTo("0");
        assertThat(resumo.quantidadeReceitas() + resumo.quantidadeDespesas()).isZero();
    }

    @Test
    void periodoInvertidoERecusado() {
        FiltroRelatorio invertido = new FiltroRelatorio(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 11, 1), null, null);
        assertThatThrownBy(() -> relatorioService.resumo(invertido)).isInstanceOf(PeriodoInvalidoException.class);
    }

    @Test
    void categoriaInexistenteERecusada() {
        when(categoriaRepository.existsById(99L)).thenReturn(false);
        FiltroRelatorio filtro = new FiltroRelatorio(NOVEMBRO.dataInicio(), NOVEMBRO.dataFim(), null, 99L);
        assertThatThrownBy(() -> relatorioService.resumo(filtro))
                .isInstanceOf(CategoriaReferenciadaInexistenteException.class);
    }
}
