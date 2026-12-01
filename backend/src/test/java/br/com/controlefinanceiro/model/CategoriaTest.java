package br.com.controlefinanceiro.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CategoriaTest {

    @Test
    void categoriaDeReceitaAceitaSomenteMovimentacoesDeReceita() {
        Categoria salario = new Categoria("Salário", TipoMovimentacao.RECEITA, null);

        assertThat(salario.aceita(TipoMovimentacao.RECEITA)).isTrue();
        assertThat(salario.aceita(TipoMovimentacao.DESPESA)).isFalse();
    }

    @Test
    void categoriaDeDespesaAceitaSomenteMovimentacoesDeDespesa() {
        Categoria mercado = new Categoria("Mercado", TipoMovimentacao.DESPESA, null);

        assertThat(mercado.aceita(TipoMovimentacao.DESPESA)).isTrue();
        assertThat(mercado.aceita(TipoMovimentacao.RECEITA)).isFalse();
    }

    @Test
    void construtorRemoveEspacosENormalizaNome() {
        Categoria categoria = new Categoria("  Saúde ", TipoMovimentacao.DESPESA, "  Plano e farmácia ");

        assertThat(categoria.getNome()).isEqualTo("Saúde");
        assertThat(categoria.getNomeNormalizado()).isEqualTo("saude");
        assertThat(categoria.getDescricao()).isEqualTo("Plano e farmácia");
    }

    @Test
    void descricaoEmBrancoViraNull() {
        Categoria categoria = new Categoria("Lazer", TipoMovimentacao.DESPESA, "   ");

        assertThat(categoria.getDescricao()).isNull();
    }

    @Test
    void alterarAplicaAMesmaNormalizacao() {
        Categoria categoria = new Categoria("Mercado", TipoMovimentacao.DESPESA, "Antiga");

        categoria.alterar(" Supermercado Açaí ", " ");

        assertThat(categoria.getNome()).isEqualTo("Supermercado Açaí");
        assertThat(categoria.getNomeNormalizado()).isEqualTo("supermercado acai");
        assertThat(categoria.getDescricao()).isNull();
        assertThat(categoria.getTipo()).isEqualTo(TipoMovimentacao.DESPESA);
    }
}
