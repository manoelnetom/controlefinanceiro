package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.controlefinanceiro.service.PeriodoUtil.Periodo;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class PeriodoUtilTest {

    @Test
    void mesDe30DiasSugereOs30DiasAnteriores() {
        assertThat(PeriodoUtil.anteriorDeMesmaDuracao(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .isEqualTo(new Periodo(LocalDate.of(2026, 10, 2), LocalDate.of(2026, 10, 31)));
    }

    @Test
    void umUnicoDia() {
        assertThat(PeriodoUtil.anteriorDeMesmaDuracao(LocalDate.of(2026, 11, 15), LocalDate.of(2026, 11, 15)))
                .isEqualTo(new Periodo(LocalDate.of(2026, 11, 14), LocalDate.of(2026, 11, 14)));
    }

    @Test
    void viraOAno() {
        assertThat(PeriodoUtil.anteriorDeMesmaDuracao(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 3, 31)))
                .isEqualTo(new Periodo(LocalDate.of(2025, 10, 3), LocalDate.of(2025, 12, 31)));
    }
}
