package br.com.controlefinanceiro.exportacao;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class FormatoBrasileiroTest {

    @Test
    void moeda() {
        assertThat(FormatoBrasileiro.moeda(new BigDecimal("1234.5"))).isEqualTo("R$ 1.234,50");
        assertThat(FormatoBrasileiro.moeda(new BigDecimal("-750.25"))).isEqualTo("-R$ 750,25");
        assertThat(FormatoBrasileiro.moeda(new BigDecimal("0"))).isEqualTo("R$ 0,00");
        assertThat(FormatoBrasileiro.moeda(new BigDecimal("999.99"))).isEqualTo("R$ 999,99");
        assertThat(FormatoBrasileiro.moeda(new BigDecimal("9999999999999.99"))).isEqualTo("R$ 9.999.999.999.999,99");
    }

    @Test
    void numeroDePlanilhaSemNotacaoCientifica() {
        assertThat(FormatoBrasileiro.numeroCsv(new BigDecimal("9999999999999.99"))).isEqualTo("9999999999999,99");
        assertThat(FormatoBrasileiro.numeroCsv(new BigDecimal("1E+3"))).isEqualTo("1000,00");
        assertThat(FormatoBrasileiro.numeroCsv(new BigDecimal("-750.25"))).isEqualTo("-750,25");
    }

    @Test
    void percentualDataEPeriodo() {
        assertThat(FormatoBrasileiro.percentual(new BigDecimal("77.4"))).isEqualTo("77,4");
        assertThat(FormatoBrasileiro.data(LocalDate.of(2026, 11, 5))).isEqualTo("05/11/2026");
        assertThat(FormatoBrasileiro.dataHora(LocalDateTime.of(2026, 12, 1, 9, 5))).isEqualTo("01/12/2026 09:05");
        assertThat(FormatoBrasileiro.periodo(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .isEqualTo("01/11/2026 a 30/11/2026");
    }

    @Test
    void filtrosETipo() {
        assertThat(FormatoBrasileiro.filtros(null, null)).isEqualTo("Sem filtros");
        assertThat(FormatoBrasileiro.filtros(TipoMovimentacao.DESPESA, "Alimentação"))
                .isEqualTo("Tipo: Despesas · Categoria: Alimentação");
        assertThat(FormatoBrasileiro.tipo(TipoMovimentacao.RECEITA)).isEqualTo("Receita");
    }
}
