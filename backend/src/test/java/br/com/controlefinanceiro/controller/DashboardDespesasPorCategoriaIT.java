package br.com.controlefinanceiro.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.IntegrationTestBase;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** US3 — Composição das despesas do mês por categoria (FR-007). */
class DashboardDespesasPorCategoriaIT extends IntegrationTestBase {

    private Categoria moradia;

    @BeforeEach
    void criarDados() {
        Categoria salario = salvarCategoria("Salário", TipoMovimentacao.RECEITA, null);
        Categoria alimentacao = salvarCategoria("Alimentação", TipoMovimentacao.DESPESA, null);
        moradia = salvarCategoria("Moradia", TipoMovimentacao.DESPESA, null);
        salvarMovimentacao("Salário", "5000.00", LocalDate.of(2026, 11, 5), salario);
        salvarMovimentacao("Supermercado", "200.75", LocalDate.of(2026, 11, 10), alimentacao);
        salvarMovimentacao("Feira", "150.00", LocalDate.of(2026, 11, 18), alimentacao);
        salvarMovimentacao("Aluguel", "1200.00", LocalDate.of(2026, 11, 1), moradia);
        salvarMovimentacao("Aluguel de outubro", "1200.00", LocalDate.of(2026, 10, 1), moradia);
    }

    @Test
    void us3_composicaoOrdenadaComPercentuais() throws Exception {
        mockMvc.perform(get("/api/dashboard/despesas-por-categoria").param("mes", "2026-11"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mes").value("2026-11"))
                .andExpect(jsonPath("$.totalDespesas").value(1550.75))
                .andExpect(jsonPath("$.categorias", hasSize(2)))
                .andExpect(jsonPath("$.categorias[*].nome", contains("Moradia", "Alimentação")))
                .andExpect(jsonPath("$.categorias[0].categoriaId").value(moradia.getId()))
                .andExpect(jsonPath("$.categorias[0].valor").value(1200.00))
                .andExpect(jsonPath("$.categorias[0].percentual").value(77.4))
                .andExpect(jsonPath("$.categorias[1].valor").value(350.75))
                .andExpect(jsonPath("$.categorias[1].percentual").value(22.6));
    }

    @Test
    void totalIgualAoResumoDoMes() throws Exception {
        mockMvc.perform(get("/api/movimentacoes/resumo").param("dataInicio", "2026-11-01").param("dataFim", "2026-11-30"))
                .andExpect(jsonPath("$.totalDespesas").value(1550.75));
    }

    @Test
    void maisDeCincoCategoriasAgrupaEmOutras() throws Exception {
        String[] nomes = {"Transporte", "Saúde", "Lazer", "Educação", "Pets"};
        String[] valores = {"90.00", "80.00", "70.00", "60.00", "50.00"};
        for (int i = 0; i < nomes.length; i++) {
            Categoria categoria = salvarCategoria(nomes[i], TipoMovimentacao.DESPESA, null);
            salvarMovimentacao(nomes[i], valores[i], LocalDate.of(2026, 11, 15), categoria);
        }

        mockMvc.perform(get("/api/dashboard/despesas-por-categoria").param("mes", "2026-11"))
                .andExpect(jsonPath("$.totalDespesas").value(1900.75))
                .andExpect(jsonPath("$.categorias", hasSize(6)))
                .andExpect(jsonPath("$.categorias[5].nome").value("Outras"))
                .andExpect(jsonPath("$.categorias[5].categoriaId").isEmpty())
                .andExpect(jsonPath("$.categorias[5].quantidadeAgrupada").value(2))
                .andExpect(jsonPath("$.categorias[5].valor").value(110.00));
    }

    @Test
    void mesSemDespesasRetornaListaVazia() throws Exception {
        mockMvc.perform(get("/api/dashboard/despesas-por-categoria").param("mes", "2026-09"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDespesas").value(0))
                .andExpect(jsonPath("$.categorias", hasSize(0)));
    }
}
