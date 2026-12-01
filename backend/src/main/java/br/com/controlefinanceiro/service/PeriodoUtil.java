package br.com.controlefinanceiro.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Regras de período dos relatórios (004). */
public final class PeriodoUtil {

    public record Periodo(LocalDate inicio, LocalDate fim) {
    }

    private PeriodoUtil() {
    }

    /**
     * Período imediatamente anterior com a mesma quantidade de dias (FR-014).
     * Ex.: 01/11/2026–30/11/2026 (30 dias) → 02/10/2026–31/10/2026.
     */
    public static Periodo anteriorDeMesmaDuracao(LocalDate inicio, LocalDate fim) {
        long dias = ChronoUnit.DAYS.between(inicio, fim) + 1;
        LocalDate fimReferencia = inicio.minusDays(1);
        return new Periodo(fimReferencia.minusDays(dias - 1), fimReferencia);
    }
}
