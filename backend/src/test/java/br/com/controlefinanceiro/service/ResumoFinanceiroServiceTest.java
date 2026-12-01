package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.controlefinanceiro.dto.ResumoFinanceiroResponse;
import br.com.controlefinanceiro.dto.TotaisPeriodo;
import br.com.controlefinanceiro.exception.PeriodoInvalidoException;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ResumoFinanceiroServiceTest {

    private static final LocalDate INICIO = LocalDate.of(2026, 11, 1);
    private static final LocalDate FIM = LocalDate.of(2026, 11, 30);

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    @InjectMocks
    private ResumoFinanceiroService resumoFinanceiroService;

    @Test
    void saldoEhReceitasMenosDespesas() {
        when(movimentacaoRepository.totaisNoPeriodo(INICIO, FIM))
                .thenReturn(new TotaisPeriodo(new BigDecimal("5800.50"), new BigDecimal("1550.75")));

        ResumoFinanceiroResponse resumo = resumoFinanceiroService.resumir(INICIO, FIM);

        assertThat(resumo.totalReceitas()).isEqualByComparingTo("5800.50");
        assertThat(resumo.totalDespesas()).isEqualByComparingTo("1550.75");
        assertThat(resumo.saldo()).isEqualByComparingTo("4249.75");
        assertThat(resumo.dataInicio()).isEqualTo(INICIO);
        assertThat(resumo.dataFim()).isEqualTo(FIM);
    }

    @Test
    void saldoPodeSerNegativo() {
        when(movimentacaoRepository.totaisNoPeriodo(INICIO, FIM))
                .thenReturn(new TotaisPeriodo(new BigDecimal("100.00"), new BigDecimal("220.00")));

        assertThat(resumoFinanceiroService.resumir(INICIO, FIM).saldo()).isEqualByComparingTo("-120.00");
    }

    @Test
    void limitesAusentesUsamDatasSentinelaEMantemNulosNaResposta() {
        when(movimentacaoRepository.totaisNoPeriodo(LocalDate.of(1, 1, 1), LocalDate.of(9999, 12, 31)))
                .thenReturn(new TotaisPeriodo(BigDecimal.ZERO, BigDecimal.ZERO));

        ResumoFinanceiroResponse resumo = resumoFinanceiroService.resumir(null, null);

        assertThat(resumo.dataInicio()).isNull();
        assertThat(resumo.dataFim()).isNull();
        assertThat(resumo.saldo()).isEqualByComparingTo("0");
    }

    @Test
    void recusaPeriodoInvalido() {
        assertThatThrownBy(() -> resumoFinanceiroService.resumir(FIM, INICIO))
                .isInstanceOf(PeriodoInvalidoException.class);
        verify(movimentacaoRepository, never()).totaisNoPeriodo(any(), any());
    }
}
