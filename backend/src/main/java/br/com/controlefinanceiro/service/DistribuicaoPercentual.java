package br.com.controlefinanceiro.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Percentuais de uma casa decimal pelo método do maior resto: a soma é exatamente 100,0.
 * Extraído de {@link ParticipacaoCategorias} (003) para ser reutilizado pelos relatórios (004, L1).
 */
final class DistribuicaoPercentual {

    private static final BigDecimal MIL_DECIMOS = BigDecimal.valueOf(1000);

    private DistribuicaoPercentual() {
    }

    /**
     * Cada valor como percentual do total, em décimos de ponto distribuídos pelo maior resto
     * (empates mantêm a ordem da lista). Total zero → todos zero; lista vazia → lista vazia.
     */
    static List<BigDecimal> emPercentuais(List<BigDecimal> valores) {
        BigDecimal total = valores.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.signum() == 0) {
            return valores.stream().map(valor -> BigDecimal.ZERO.setScale(1)).toList();
        }
        int quantidade = valores.size();
        int[] decimos = new int[quantidade];
        BigDecimal[] restos = new BigDecimal[quantidade];
        int distribuidos = 0;
        for (int i = 0; i < quantidade; i++) {
            BigDecimal exato = valores.get(i).multiply(MIL_DECIMOS).divide(total, 12, RoundingMode.DOWN);
            decimos[i] = exato.setScale(0, RoundingMode.DOWN).intValueExact();
            restos[i] = exato.subtract(BigDecimal.valueOf(decimos[i]));
            distribuidos += decimos[i];
        }
        List<Integer> ordem = IntStream.range(0, quantidade).boxed()
                .sorted(Comparator.comparing((Integer i) -> restos[i]).reversed())
                .toList();
        for (int k = 0; k < 1000 - distribuidos; k++) {
            decimos[ordem.get(k)]++;
        }
        return IntStream.of(decimos).mapToObj(d -> BigDecimal.valueOf(d, 1)).toList();
    }
}
