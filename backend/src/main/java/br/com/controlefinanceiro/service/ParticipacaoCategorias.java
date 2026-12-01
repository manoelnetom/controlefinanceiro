package br.com.controlefinanceiro.service;

import br.com.controlefinanceiro.dto.ParticipacaoCategoria;
import br.com.controlefinanceiro.dto.TotalPorCategoria;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Composição das despesas por categoria (FR-007, research R5 da 003): até 5 categorias e o grupo
 * "Outras" somado a partir dos valores originais (soma exata), com percentuais de uma casa
 * decimal pelo método do maior resto (soma exatamente 100,0 — {@link DistribuicaoPercentual}).
 */
final class ParticipacaoCategorias {

    static final int MAXIMO_CATEGORIAS = 5;
    static final String NOME_OUTRAS = "Outras";

    private ParticipacaoCategorias() {
    }

    /** {@code totais} deve vir em ordem decrescente de valor (como na consulta agregada). */
    static List<ParticipacaoCategoria> calcular(List<TotalPorCategoria> totais) {
        List<Grupo> grupos = agrupar(totais);
        BigDecimal total = grupos.stream().map(Grupo::valor).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.signum() == 0) {
            return List.of();
        }
        List<BigDecimal> percentuais = DistribuicaoPercentual.emPercentuais(grupos.stream().map(Grupo::valor).toList());
        return IntStream.range(0, grupos.size())
                .mapToObj(i -> grupos.get(i).paraParticipacao(percentuais.get(i)))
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

    private record Grupo(Long categoriaId, String nome, BigDecimal valor, int quantidadeAgrupada) {

        ParticipacaoCategoria paraParticipacao(BigDecimal percentual) {
            return new ParticipacaoCategoria(categoriaId, nome, valor, percentual, quantidadeAgrupada);
        }
    }
}
