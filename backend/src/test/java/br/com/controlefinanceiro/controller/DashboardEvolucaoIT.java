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

/** US3 — Evolução dos últimos 6 meses (FR-006). */
class DashboardEvolucaoIT extends IntegrationTestBase {

    @BeforeEach
    void criarDados() {
        Categoria salario = salvarCategoria("Salário", TipoMovimentacao.RECEITA, null);
        Categoria alimentacao = salvarCategoria("Alimentação", TipoMovimentacao.DESPESA, null);
        salvarMovimentacao("Salário de junho", "4000.00", LocalDate.of(2026, 6, 5), salario);
        salvarMovimentacao("Salário de novembro", "5000.00", LocalDate.of(2026, 11, 5), salario);
        salvarMovimentacao("Freela", "800.50", LocalDate.of(2026, 11, 20), salario);
        salvarMovimentacao("Supermercado", "350.75", LocalDate.of(2026, 11, 10), alimentacao);
        salvarMovimentacao("Fora da janela", "999.00", LocalDate.of(2026, 5, 31), alimentacao);
    }

    @Test
    void us3_seisMesesComZerosNosVazios() throws Exception {
        mockMvc.perform(get("/api/dashboard/evolucao").param("mes", "2026-11"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mesFinal").value("2026-11"))
                .andExpect(jsonPath("$.meses", hasSize(6)))
                .andExpect(jsonPath("$.meses[*].mes",
                        contains("2026-06", "2026-07", "2026-08", "2026-09", "2026-10", "2026-11")))
                .andExpect(jsonPath("$.meses[0].receitas").value(4000.00))
                .andExpect(jsonPath("$.meses[0].despesas").value(0))
                .andExpect(jsonPath("$.meses[1].receitas").value(0))
                .andExpect(jsonPath("$.meses[1].saldo").value(0))
                .andExpect(jsonPath("$.meses[5].receitas").value(5800.50))
                .andExpect(jsonPath("$.meses[5].despesas").value(350.75))
                .andExpect(jsonPath("$.meses[5].saldo").value(5449.75));
    }

    @Test
    void consistenteComOResumoDoMes() throws Exception {
        mockMvc.perform(get("/api/movimentacoes/resumo").param("dataInicio", "2026-11-01").param("dataFim", "2026-11-30"))
                .andExpect(jsonPath("$.totalReceitas").value(5800.50))
                .andExpect(jsonPath("$.saldo").value(5449.75));
    }

    @Test
    void mesesFuturosEVaziosRetornamZeros() throws Exception {
        mockMvc.perform(get("/api/dashboard/evolucao").param("mes", "2030-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meses", hasSize(6)))
                .andExpect(jsonPath("$.meses[5].mes").value("2030-01"))
                .andExpect(jsonPath("$.meses[5].saldo").value(0));
    }

    @Test
    void mesInvalido() throws Exception {
        mockMvc.perform(get("/api/dashboard/evolucao").param("mes", "2026-13"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("REQUISICAO_INVALIDA"));
    }
}
