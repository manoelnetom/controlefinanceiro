package br.com.controlefinanceiro.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.IntegrationTestBase;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.Movimentacao;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/** US5 — Excluir movimentação (critérios de aceitação 9 e 16; FR-026). */
class MovimentacaoExclusaoIT extends IntegrationTestBase {

    private Categoria salario;
    private Movimentacao freela;
    private Movimentacao supermercado;

    @BeforeEach
    void criarDados() {
        salario = salvarCategoria("Salário", TipoMovimentacao.RECEITA, null);
        Categoria alimentacao = salvarCategoria("Alimentação", TipoMovimentacao.DESPESA, null);
        salvarMovimentacao("Salário de novembro", "5000.00", LocalDate.of(2026, 11, 5), salario);
        freela = salvarMovimentacao("Freela", "800.50", LocalDate.of(2026, 11, 20), salario);
        supermercado = salvarMovimentacao("Supermercado", "350.75", LocalDate.of(2026, 11, 10), alimentacao);
        salvarMovimentacao("Aluguel", "1200.00", LocalDate.of(2026, 11, 1), alimentacao);
    }

    private ResultActions resumoDeNovembro() throws Exception {
        return mockMvc.perform(get("/api/movimentacoes/resumo")
                .param("dataInicio", "2026-11-01").param("dataFim", "2026-11-30"));
    }

    @Test
    void criterio9_excluiMovimentacao() throws Exception {
        mockMvc.perform(delete("/api/movimentacoes/{id}", supermercado.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/movimentacoes/{id}", supermercado.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void criterio16_exclusaoRefleteNoResumo() throws Exception {
        resumoDeNovembro()
                .andExpect(jsonPath("$.totalReceitas").value(5800.50))
                .andExpect(jsonPath("$.saldo").value(4249.75));

        mockMvc.perform(delete("/api/movimentacoes/{id}", freela.getId())).andExpect(status().isNoContent());

        resumoDeNovembro()
                .andExpect(jsonPath("$.totalReceitas").value(5000.00))
                .andExpect(jsonPath("$.saldo").value(3449.25));
    }

    @Test
    void movimentacaoInexistenteRetorna404() throws Exception {
        mockMvc.perform(delete("/api/movimentacoes/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("MOVIMENTACAO_NAO_ENCONTRADA"));
    }

    @Test
    void categoriaSoPodeSerExcluidaDepoisDaUltimaMovimentacao() throws Exception {
        mockMvc.perform(delete("/api/categorias/{id}", salario.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CATEGORIA_EM_USO"));

        for (Movimentacao movimentacao : movimentacaoRepository.findAll()) {
            if (movimentacao.getTipo() == TipoMovimentacao.RECEITA) {
                mockMvc.perform(delete("/api/movimentacoes/{id}", movimentacao.getId()))
                        .andExpect(status().isNoContent());
            }
        }

        mockMvc.perform(delete("/api/categorias/{id}", salario.getId()))
                .andExpect(status().isNoContent());
    }
}
