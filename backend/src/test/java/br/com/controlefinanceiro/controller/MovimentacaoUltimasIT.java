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

/** US4 — Últimas movimentações via listagem existente com o parâmetro opcional limite (L1). */
class MovimentacaoUltimasIT extends IntegrationTestBase {

    @BeforeEach
    void criarDados() {
        Categoria alimentacao = salvarCategoria("Alimentação", TipoMovimentacao.DESPESA, null);
        for (int dia = 1; dia <= 8; dia++) {
            salvarMovimentacao("Compra " + dia, dia + ".00", LocalDate.of(2026, 11, dia * 3), alimentacao);
        }
        salvarMovimentacao("Outro mês", "5.00", LocalDate.of(2026, 12, 2), alimentacao);
    }

    @Test
    void us4_limiteTrazAsMaisRecentesNaOrdemDaListagem() throws Exception {
        mockMvc.perform(get("/api/movimentacoes").param("dataInicio", "2026-11-01").param("dataFim", "2026-11-30")
                        .param("limite", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[*].descricao", contains("Compra 8", "Compra 7", "Compra 6", "Compra 5", "Compra 4")))
                .andExpect(jsonPath("$[0].categoriaNome").value("Alimentação"));
    }

    @Test
    void limiteForaDaFaixaEhRecusado() throws Exception {
        for (String limite : new String[] {"0", "51"}) {
            mockMvc.perform(get("/api/movimentacoes").param("limite", limite))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                    .andExpect(jsonPath("$.erros[0].campo").value("limite"))
                    .andExpect(jsonPath("$.erros[0].mensagem").value("O limite deve estar entre 1 e 50."));
        }
    }

    @Test
    void semLimiteAListagemContinuaIgual() throws Exception {
        mockMvc.perform(get("/api/movimentacoes").param("dataInicio", "2026-11-01").param("dataFim", "2026-11-30"))
                .andExpect(jsonPath("$", hasSize(8)));
    }
}
