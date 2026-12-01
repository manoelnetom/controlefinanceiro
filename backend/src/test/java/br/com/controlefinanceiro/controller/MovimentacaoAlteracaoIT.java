package br.com.controlefinanceiro.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.IntegrationTestBase;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.Movimentacao;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** US4 — Alterar movimentação (critérios de aceitação 8 e 16). */
class MovimentacaoAlteracaoIT extends IntegrationTestBase {

    private Categoria salario;
    private Categoria alimentacao;
    private Movimentacao supermercado;

    @BeforeEach
    void criarDados() {
        salario = salvarCategoria("Salário", TipoMovimentacao.RECEITA, null);
        alimentacao = salvarCategoria("Alimentação", TipoMovimentacao.DESPESA, null);
        salvarMovimentacao("Salário de novembro", "5000.00", LocalDate.of(2026, 11, 5), salario);
        salvarMovimentacao("Freela", "800.50", LocalDate.of(2026, 11, 20), salario);
        supermercado = salvarMovimentacao("Supermercado", "350.75", LocalDate.of(2026, 11, 10), alimentacao);
        salvarMovimentacao("Aluguel", "1200.00", LocalDate.of(2026, 11, 1), alimentacao);
    }

    private ResultActions alterar(Long id, String descricao, String valor, String data, String tipo, Long categoriaId)
            throws Exception {
        String json = "{\"descricao\": \"%s\", \"valor\": %s, \"data\": \"%s\", \"tipo\": \"%s\", \"categoriaId\": %s}"
                .formatted(descricao, valor, data, tipo, categoriaId);
        return mockMvc.perform(put("/api/movimentacoes/{id}", id).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions resumoDeNovembro() throws Exception {
        return mockMvc.perform(get("/api/movimentacoes/resumo")
                .param("dataInicio", "2026-11-01").param("dataFim", "2026-11-30"));
    }

    private void assertSupermercadoInalterado() {
        Movimentacao salva = movimentacaoRepository.findComCategoriaById(supermercado.getId()).orElseThrow();
        assertThat(salva.getValor()).isEqualByComparingTo("350.75");
        assertThat(salva.getTipo()).isEqualTo(TipoMovimentacao.DESPESA);
        assertThat(salva.getCategoria().getId()).isEqualTo(alimentacao.getId());
    }

    @Test
    void criterio8_alteraValorEData() throws Exception {
        alterar(supermercado.getId(), "Supermercado", "420.00", "2026-11-12", "DESPESA", alimentacao.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(supermercado.getId()))
                .andExpect(jsonPath("$.valor").value(420.00))
                .andExpect(jsonPath("$.data").value("2026-11-12"));
    }

    @Test
    void criterio16_alteracaoRefleteNoResumo() throws Exception {
        resumoDeNovembro()
                .andExpect(jsonPath("$.totalDespesas").value(1550.75))
                .andExpect(jsonPath("$.saldo").value(4249.75));

        alterar(supermercado.getId(), "Supermercado", "420.00", "2026-11-12", "DESPESA", alimentacao.getId())
                .andExpect(status().isOk());

        resumoDeNovembro()
                .andExpect(jsonPath("$.totalDespesas").value(1620.00))
                .andExpect(jsonPath("$.saldo").value(4180.50));
    }

    @Test
    void moverDataParaForaDoPeriodoRetiraDoResumo() throws Exception {
        alterar(supermercado.getId(), "Supermercado", "350.75", "2026-12-02", "DESPESA", alimentacao.getId())
                .andExpect(status().isOk());

        resumoDeNovembro().andExpect(jsonPath("$.totalDespesas").value(1200.00));
    }

    @Test
    void trocaDeTipoComCategoriaCompativel() throws Exception {
        alterar(supermercado.getId(), "Reembolso", "350.75", "2026-11-10", "RECEITA", salario.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("RECEITA"))
                .andExpect(jsonPath("$.categoriaNome").value("Salário"));
    }

    @Test
    void trocaDeTipoComCategoriaIncompativelEhRecusadaSemAlterar() throws Exception {
        alterar(supermercado.getId(), "Reembolso", "350.75", "2026-11-10", "RECEITA", alimentacao.getId())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CATEGORIA_INCOMPATIVEL"));
        assertSupermercadoInalterado();
    }

    @Test
    void valorZeroEhRecusadoSemAlterar() throws Exception {
        alterar(supermercado.getId(), "Supermercado", "0", "2026-11-10", "DESPESA", alimentacao.getId())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                .andExpect(jsonPath("$.erros[0].campo").value("valor"));
        assertSupermercadoInalterado();
    }

    @Test
    void movimentacaoInexistenteRetorna404() throws Exception {
        alterar(999999L, "X", "1.00", "2026-11-10", "DESPESA", alimentacao.getId())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("MOVIMENTACAO_NAO_ENCONTRADA"));
    }
}
