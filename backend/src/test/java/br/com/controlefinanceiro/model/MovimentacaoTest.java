package br.com.controlefinanceiro.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class MovimentacaoTest {

    private final Categoria alimentacao = new Categoria("Alimentação", TipoMovimentacao.DESPESA, null);
    private final Categoria salario = new Categoria("Salário", TipoMovimentacao.RECEITA, null);

    @Test
    void construtorRemoveEspacosDaDescricaoEGuardaOsCampos() {
        Movimentacao movimentacao = new Movimentacao("  Supermercado ", new BigDecimal("350.75"),
                LocalDate.of(2026, 11, 10), TipoMovimentacao.DESPESA, alimentacao);

        assertThat(movimentacao.getDescricao()).isEqualTo("Supermercado");
        assertThat(movimentacao.getValor()).isEqualByComparingTo("350.75");
        assertThat(movimentacao.getData()).isEqualTo(LocalDate.of(2026, 11, 10));
        assertThat(movimentacao.getTipo()).isEqualTo(TipoMovimentacao.DESPESA);
        assertThat(movimentacao.getCategoria()).isSameAs(alimentacao);
    }

    @Test
    void alterarSubstituiTodosOsCampos() {
        Movimentacao movimentacao = new Movimentacao("Supermercado", new BigDecimal("350.75"),
                LocalDate.of(2026, 11, 10), TipoMovimentacao.DESPESA, alimentacao);

        movimentacao.alterar(" Freela ", new BigDecimal("800.50"), LocalDate.of(2026, 11, 20),
                TipoMovimentacao.RECEITA, salario);

        assertThat(movimentacao.getDescricao()).isEqualTo("Freela");
        assertThat(movimentacao.getValor()).isEqualByComparingTo("800.50");
        assertThat(movimentacao.getData()).isEqualTo(LocalDate.of(2026, 11, 20));
        assertThat(movimentacao.getTipo()).isEqualTo(TipoMovimentacao.RECEITA);
        assertThat(movimentacao.getCategoria()).isSameAs(salario);
    }
}
