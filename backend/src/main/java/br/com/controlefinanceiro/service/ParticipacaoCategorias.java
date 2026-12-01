package br.com.controlefinanceiro.service;

import br.com.controlefinanceiro.dto.ParticipacaoCategoria;
import br.com.controlefinanceiro.dto.TotalPorCategoria;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Composição das despesas por categoria (FR-007, research R5 da 003): até 5 categorias e o grupo
 * "Outras" somado a partir dos valores originais (soma exata), com percentuais de uma casa
 * decimal pelo método do maior resto (soma exatamente 100,0).
 */
final class ParticipacaoCategorias {

    static final int MAXIMO_CATEGORIAS = 5;
    static final String NOME_OUTRAS = "Outras";
    private static final BigDecimal MIL_DECIMOS = BigDecimal.valueOf(1000);

    private ParticipacaoCategorias() {
    }

    /** {@code totais} deve vir em ordem decrescente de valor (como na consulta agregada). */
    static List<ParticipacaoCategoria> calcular(List<TotalPorCategoria> totais) {
        List<Grupo> grupos = agrupar(totais);
        BigDecimal total = grupos.stream().map(Grupo::valor).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.signum() == 0) {
            return List.of();
        }
        int[] decimos = distribuirDecimos(grupos, total);
        return IntStream.range(0, grupos.size())
                .mapToObj(i -> grupos.get(i).paraParticipacao(BigDecimal.valueOf(decimos[i], 1)))
                .toList();
    }

    private static List<Grupo> agrupar(List<TotalPorCategoria> totais) {
        List<Grupo> grupos = new ArrayList<>();
        if (totais.size() <= MAXIMO_CATEGORIAS) {
            totais.forEach(t -> grupos.add(new Grupo(t.categoriaId(), t.nome(), t.total(), 1)));
            return grupos;
        }
        totais.subList(0, MAXIMO_CATEGORIAS)
                .forEach(t -> grupos.add(new Grupo(t.categoriaId(), t.nome(), t.total(), 1)));
        List<TotalPorCategoria> restantes = totais.subList(MAXIMO_CATEGORIAS, totais.size());
        BigDecimal somaRestantes = restantes.stream().map(TotalPorCategoria::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        grupos.add(new Grupo(null, NOME_OUTRAS, somaRestantes, restantes.size()));
        return grupos;
    }

    /** Maior resto em décimos de ponto percentual: soma sempre 1000 décimos (100,0%). */
    private static int[] distribuirDecimos(List<Grupo> grupos, BigDecimal total) {
        int quantidade = grupos.size();
        int[] decimos = new int[quantidade];
        BigDecimal[] restos = new BigDecimal[quantidade];
        int distribuidos = 0;
        for (int i = 0; i < quantidade; i++) {
            BigDecimal exato = grupos.get(i).valor().multiply(MIL_DECIMOS).divide(total, 12, RoundingMode.DOWN);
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
        return decimos;
    }

    private record Grupo(Long categoriaId, String nome, BigDecimal valor, int quantidadeAgrupada) {

        ParticipacaoCategoria paraParticipacao(BigDecimal percentual) {
            return new ParticipacaoCategoria(categoriaId, nome, valor, percentual, quantidadeAgrupada);
        }
    }
}
