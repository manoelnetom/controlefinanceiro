package br.com.controlefinanceiro.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** US5 — Comparação entre períodos (RN07, RN08). */
class RelatorioComparacaoIT extends RelatorioITBase {

    private static MockHttpServletRequestBuilder novembro() {
        return get("/api/relatorios/comparacao").param("dataInicio", "2026-11-01").param("dataFim", "2026-11-30");
    }

    @Test
    void us5_cenario1_periodosExplicitos() throws Exception {
        criarMassaDoQuickstart();
        mockMvc.perform(novembro().param("referenciaInicio", "2026-10-01").param("referenciaFim", "2026-10-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.analisado.totalReceitas").value(5800.50))
                .andExpect(jsonPath("$.referencia.totalReceitas").value(5000.00))
                .andExpect(jsonPath("$.referencia.totalDespesas").value(1240.60))
                .andExpect(jsonPath("$.receitas.absoluta").value(800.50))
                .andExpect(jsonPath("$.receitas.percentual").value(16.0))
                .andExpect(jsonPath("$.despesas.absoluta").value(310.15))
                .andExpect(jsonPath("$.despesas.percentual").value(25.0))
                .andExpect(jsonPath("$.saldo.absoluta").value(490.35))
                .andExpect(jsonPath("$.saldo.percentual").value(13.0));
    }

    @Test
    void us5_cenario4_referenciaSugerida() throws Exception {
        criarMassaDoQuickstart();
        mockMvc.perform(novembro())
                .andExpect(jsonPath("$.referencia.dataInicio").value("2026-10-02"))
                .andExpect(jsonPath("$.referencia.dataFim").value("2026-10-31"))
                .andExpect(jsonPath("$.receitas.absoluta").value(800.50))
                .andExpect(jsonPath("$.despesas.absoluta").value(310.15))
                .andExpect(jsonPath("$.saldo.percentual").value(13.0));
    }

    @Test
    void us5_cenario2_referenciaZeradaNaoTemBase() throws Exception {
        criarMassaDoQuickstart();
        mockMvc.perform(novembro().param("referenciaInicio", "2030-01-01").param("referenciaFim", "2030-01-31"))
                .andExpect(jsonPath("$.receitas.percentual").isEmpty())
                .andExpect(jsonPath("$.despesas.percentual").isEmpty())
                .andExpect(jsonPath("$.saldo.percentual").isEmpty())
                .andExpect(jsonPath("$.receitas.absoluta").value(5800.50))
                .andExpect(jsonPath("$.despesas.absoluta").value(1550.75));
    }

    @Test
    void us5_cenario3_saldoDeReferenciaNegativo() throws Exception {
        Categoria receita = salvarCategoria("Salário", TipoMovimentacao.RECEITA, null);
        Categoria despesa = salvarCategoria("Moradia", TipoMovimentacao.DESPESA, null);
        salvarMovimentacao("Salário", "300.00", LocalDate.of(2026, 10, 5), receita);
        salvarMovimentacao("Aluguel", "500.00", LocalDate.of(2026, 10, 6), despesa);
        salvarMovimentacao("Salário", "400.00", LocalDate.of(2026, 11, 5), receita);
        salvarMovimentacao("Aluguel", "300.00", LocalDate.of(2026, 11, 6), despesa);

        mockMvc.perform(novembro().param("referenciaInicio", "2026-10-01").param("referenciaFim", "2026-10-31"))
                .andExpect(jsonPath("$.referencia.saldo").value(-200.00))
                .andExpect(jsonPath("$.analisado.saldo").value(100.00))
                .andExpect(jsonPath("$.saldo.absoluta").value(300.00))
                .andExpect(jsonPath("$.saldo.percentual").value(150.0));
    }

    @Test
    void filtrosValemParaOsDoisPeriodos() throws Exception {
        criarMassaDoQuickstart();
        mockMvc.perform(novembro().param("tipo", "DESPESA"))
                .andExpect(jsonPath("$.analisado.totalReceitas").value(0))
                .andExpect(jsonPath("$.referencia.totalReceitas").value(0))
                .andExpect(jsonPath("$.referencia.totalDespesas").value(1240.60))
                .andExpect(jsonPath("$.receitas.percentual").isEmpty());
    }

    @Test
    void referenciaIncompletaIndicaOCampo() throws Exception {
        mockMvc.perform(novembro().param("referenciaInicio", "2026-10-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                .andExpect(jsonPath("$.erros[0].campo").value("referenciaFim"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("Informe as duas datas do período de referência."));
        mockMvc.perform(novembro().param("referenciaFim", "2026-10-31"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("referenciaInicio"));
    }

    @Test
    void referenciaInvertidaERecusada() throws Exception {
        mockMvc.perform(novembro().param("referenciaInicio", "2026-10-31").param("referenciaFim", "2026-10-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("PERIODO_INVALIDO"));
    }
}
