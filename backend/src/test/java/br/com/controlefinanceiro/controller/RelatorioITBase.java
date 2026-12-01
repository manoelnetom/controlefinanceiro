package br.com.controlefinanceiro.controller;

import br.com.controlefinanceiro.IntegrationTestBase;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.time.LocalDate;

/** Massa de dados do quickstart da 004 (seção 2). */
abstract class RelatorioITBase extends IntegrationTestBase {

    protected Categoria salario;
    protected Categoria freelance;
    protected Categoria moradia;
    protected Categoria alimentacao;

    protected void criarMassaDoQuickstart() {
        salario = salvarCategoria("Salário", TipoMovimentacao.RECEITA, null);
        freelance = salvarCategoria("Freelance", TipoMovimentacao.RECEITA, null);
        moradia = salvarCategoria("Moradia", TipoMovimentacao.DESPESA, null);
        alimentacao = salvarCategoria("Alimentação", TipoMovimentacao.DESPESA, null);
        salvarMovimentacao("Salário de outubro", "5000.00", LocalDate.of(2026, 10, 5), salario);
        salvarMovimentacao("Aluguel de outubro", "1000.00", LocalDate.of(2026, 10, 2), moradia);
        salvarMovimentacao("Feira", "240.60", LocalDate.of(2026, 10, 12), alimentacao);
        salvarMovimentacao("Salário de novembro", "5000.00", LocalDate.of(2026, 11, 5), salario);
        salvarMovimentacao("Freela", "800.50", LocalDate.of(2026, 11, 20), freelance);
        salvarMovimentacao("Aluguel", "1200.00", LocalDate.of(2026, 11, 1), moradia);
        salvarMovimentacao("Supermercado", "200.75", LocalDate.of(2026, 11, 10), alimentacao);
        salvarMovimentacao("Padaria; \"café\"", "150.00", LocalDate.of(2026, 11, 18), alimentacao);
        salvarMovimentacao("Presentes", "99.90", LocalDate.of(2026, 12, 31), alimentacao);
    }
}
