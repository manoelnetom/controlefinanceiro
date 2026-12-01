package br.com.controlefinanceiro.service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Variação percentual entre um valor e sua referência — regra única do Dashboard (003) e da
 * comparação de períodos (004, L2): (atual − referência) / |referência| × 100, uma casa decimal,
 * meio para cima; {@code null} quando a referência é zero ("sem base de comparação").
 * Dividir pelo valor absoluto faz o sinal acompanhar a melhora/piora mesmo com referência negativa.
 */
public final class CalculoVariacao {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    private CalculoVariacao() {
    }

    public static BigDecimal percentual(BigDecimal atual, BigDecimal referencia) {
        if (referencia.signum() == 0) {
            return null;
        }
        return atual.subtract(referencia)
                .multiply(CEM)
                .divide(referencia.abs(), MathContext.DECIMAL64)
                .setScale(1, RoundingMode.HALF_UP);
    }
}
