package br.com.controlefinanceiro.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.IntegrationTestBase;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.Movimentacao;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** SC-005 / FR-015: alterações nas movimentações aparecem imediatamente no dashboard (sem cache). */
class DashboardConsistenciaIT extends IntegrationTestBase {

    @Test
    void alteracaoEExclusaoRefletemNosTresEndpoints() throws Exception {
        Categoria salario = salvarCategoria("Salário", TipoMovimentacao.RECEITA, null);
        Categoria moradia = salvarCategoria("Moradia", TipoMovimentacao.DESPESA, null);
        Categoria alimentacao = salvarCategoria("Alimentação", TipoMovimentacao.DESPESA, null);
        salvarMovimentacao("Salário", "5000.00", LocalDate.of(2026, 11, 5), salario);
        Movimentacao aluguel = salvarMovimentacao("Aluguel", "1200.00", LocalDate.of(2026, 11, 1), moradia);
        Movimentacao feira = salvarMovimentacao("Feira", "350.75", LocalDate.of(2026, 11, 10), alimentacao);

        mockMvc.perform(put("/api/movimentacoes/{id}", feira.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descricao\": \"Feira\", \"valor\": 400.00, \"data\": \"2026-11-10\", "
                                + "\"tipo\": \"DESPESA\", \"categoriaId\": " + alimentacao.getId() + "}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/dashboard/indicadores").param("mes", "2026-11"))
                .andExpect(jsonPath("$.despesas.atual").value(1600.00));
        mockMvc.perform(get("/api/dashboard/evolucao").param("mes", "2026-11"))
                .andExpect(jsonPath("$.meses[5].despesas").value(1600.00));
        mockMvc.perform(get("/api/dashboard/despesas-por-categoria").param("mes", "2026-11"))
                .andExpect(jsonPath("$.categorias[1].valor").value(400.00));

        mockMvc.perform(delete("/api/movimentacoes/{id}", aluguel.getId())).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/dashboard/indicadores").param("mes", "2026-11"))
                .andExpect(jsonPath("$.despesas.atual").value(400.00))
                .andExpect(jsonPath("$.saldo.atual").value(4600.00));
        mockMvc.perform(get("/api/dashboard/evolucao").param("mes", "2026-11"))
                .andExpect(jsonPath("$.meses[5].saldo").value(4600.00));
        mockMvc.perform(get("/api/dashboard/despesas-por-categoria").param("mes", "2026-11"))
                .andExpect(jsonPath("$.categorias.length()").value(1))
                .andExpect(jsonPath("$.categorias[0].nome").value("Alimentação"))
                .andExpect(jsonPath("$.categorias[0].percentual").value(100.0));
    }
}
