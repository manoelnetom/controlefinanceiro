package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CalculoVariacaoTest {

    private static BigDecimal variacao(String atual, String referencia) {
        return CalculoVariacao.percentual(new BigDecimal(atual), new BigDecimal(referencia));
    }

    @Test
    void exemplosDaComparacao() {
        assertThat(variacao("1550.75", "1240.60")).isEqualTo(new BigDecimal("25.0"));
        assertThat(variacao("4249.75", "3759.40")).isEqualTo(new BigDecimal("13.0"));
        assertThat(variacao("5800.50", "5000.00")).isEqualTo(new BigDecimal("16.0"));
    }

    @Test
    void referenciaNegativaUsaValorAbsoluto() {
        assertThat(variacao("100.00", "-200.00")).isEqualTo(new BigDecimal("150.0"));
        assertThat(variacao("-300.00", "-200.00")).isEqualTo(new BigDecimal("-50.0"));
    }

    @Test
    void arredondaMeioParaCima() {
        assertThat(variacao("133.35", "100")).isEqualTo(new BigDecimal("33.4"));
    }

    @Test
    void semBaseDeComparacao() {
        assertThat(variacao("100.00", "0")).isNull();
        assertThat(variacao("0", "0.00")).isNull();
    }
}
