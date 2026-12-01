package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class DistribuicaoPercentualTest {

    private static List<BigDecimal> valores(String... valores) {
        return Stream.of(valores).map(BigDecimal::new).toList();
    }

    private static List<BigDecimal> percentuais(String... esperados) {
        return Stream.of(esperados).map(BigDecimal::new).toList();
    }

    @Test
    void despesasDoExemploDaSpec() {
        assertThat(DistribuicaoPercentual.emPercentuais(valores("1200.00", "350.75")))
                .isEqualTo(percentuais("77.4", "22.6"));
    }

    @Test
    void receitasDoExemploDaSpec() {
        assertThat(DistribuicaoPercentual.emPercentuais(valores("5000.00", "800.50")))
                .isEqualTo(percentuais("86.2", "13.8"));
    }

    @Test
    void empatesFavorecemAOrdemDaLista() {
        assertThat(DistribuicaoPercentual.emPercentuais(valores("10.00", "10.00", "10.00")))
                .isEqualTo(percentuais("33.4", "33.3", "33.3"));
    }

    @Test
    void somaSempreCemComMuitasCategorias() {
        List<BigDecimal> resultado = DistribuicaoPercentual.emPercentuais(
                Stream.iterate(new BigDecimal("1.01"), v -> v.add(new BigDecimal("3.17"))).limit(30).toList());
        assertThat(resultado.stream().reduce(BigDecimal.ZERO, BigDecimal::add)).isEqualByComparingTo("100.0");
    }

    @Test
    void listaVaziaETotalZero() {
        assertThat(DistribuicaoPercentual.emPercentuais(List.of())).isEmpty();
        assertThat(DistribuicaoPercentual.emPercentuais(valores("0.00"))).isEqualTo(percentuais("0.0"));
    }
}
