package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.controlefinanceiro.dto.ParticipacaoCategoria;
import br.com.controlefinanceiro.dto.TotalPorCategoria;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class ParticipacaoCategoriasTest {

    private static TotalPorCategoria total(long id, String nome, String valor) {
        return new TotalPorCategoria(id, nome, new BigDecimal(valor));
    }

    private static BigDecimal somaValores(List<ParticipacaoCategoria> itens) {
        return itens.stream().map(ParticipacaoCategoria::valor).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal somaPercentuais(List<ParticipacaoCategoria> itens) {
        return itens.stream().map(ParticipacaoCategoria::percentual).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void duasCategoriasPeloMaiorResto() {
        List<ParticipacaoCategoria> itens = ParticipacaoCategorias.calcular(List.of(
                total(4, "Moradia", "1200.00"), total(2, "Alimentação", "350.75")));

        assertThat(itens).extracting(ParticipacaoCategoria::nome).containsExactly("Moradia", "Alimentação");
        assertThat(itens.get(0).percentual()).isEqualByComparingTo("77.4");
        assertThat(itens.get(1).percentual()).isEqualByComparingTo("22.6");
        assertThat(itens).allMatch(item -> item.quantidadeAgrupada() == 1);
    }

    @Test
    void acimaDeCincoCategoriasAgrupaEmOutrasComSomaExata() {
        List<TotalPorCategoria> totais = List.of(
                total(1, "Moradia", "1200.00"), total(2, "Alimentação", "350.75"), total(3, "Transporte", "200.10"),
                total(4, "Saúde", "150.33"), total(5, "Lazer", "99.99"), total(6, "Educação", "45.67"),
                total(7, "Pets", "12.34"));

        List<ParticipacaoCategoria> itens = ParticipacaoCategorias.calcular(totais);

        assertThat(itens).hasSize(6);
        ParticipacaoCategoria outras = itens.get(5);
        assertThat(outras.nome()).isEqualTo("Outras");
        assertThat(outras.categoriaId()).isNull();
        assertThat(outras.quantidadeAgrupada()).isEqualTo(2);
        assertThat(outras.valor()).isEqualByComparingTo("58.01");
        assertThat(somaValores(itens)).isEqualByComparingTo("2059.18");
        assertThat(somaPercentuais(itens)).isEqualByComparingTo("100.0");
    }

    @Test
    void valoresIguaisSomam100ComDesempatePelaOrdem() {
        List<ParticipacaoCategoria> itens = ParticipacaoCategorias.calcular(List.of(
                total(1, "A", "10.00"), total(2, "B", "10.00"), total(3, "C", "10.00")));

        assertThat(itens).extracting(item -> item.percentual().toPlainString())
                .containsExactly("33.4", "33.3", "33.3");
    }

    @Test
    void exatamenteCincoCategoriasNaoCriaOutras() {
        List<ParticipacaoCategoria> itens = ParticipacaoCategorias.calcular(List.of(
                total(1, "A", "50.00"), total(2, "B", "20.00"), total(3, "C", "15.00"),
                total(4, "D", "10.00"), total(5, "E", "5.00")));

        assertThat(itens).hasSize(5).noneMatch(item -> item.nome().equals("Outras"));
        assertThat(somaPercentuais(itens)).isEqualByComparingTo("100.0");
    }

    @Test
    void semDespesasRetornaListaVazia() {
        assertThat(ParticipacaoCategorias.calcular(List.of())).isEmpty();
    }
}
