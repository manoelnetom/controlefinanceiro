package br.com.controlefinanceiro.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** US3 — Filtros por tipo e categoria valem para todas as seções (Clarification Q1). */
class RelatorioFiltrosIT extends RelatorioITBase {

    @BeforeEach
    void dados() {
        criarMassaDoQuickstart();
    }

    private static MockHttpServletRequestBuilder novembro(String secao) {
        return get("/api/relatorios/" + secao).param("dataInicio", "2026-11-01").param("dataFim", "2026-11-30");
    }

    @Test
    void filtroDeTipo() throws Exception {
        mockMvc.perform(novembro("resumo").param("tipo", "DESPESA"))
                .andExpect(jsonPath("$.tipo").value("DESPESA"))
                .andExpect(jsonPath("$.totalReceitas").value(0))
                .andExpect(jsonPath("$.quantidadeReceitas").value(0))
                .andExpect(jsonPath("$.totalDespesas").value(1550.75))
                .andExpect(jsonPath("$.quantidadeDespesas").value(3))
                .andExpect(jsonPath("$.saldo").value(-1550.75));
        mockMvc.perform(novembro("categorias").param("tipo", "DESPESA"))
                .andExpect(jsonPath("$.receitas").isEmpty())
                .andExpect(jsonPath("$.despesas.length()").value(2));
    }

    @Test
    void filtroDeCategoria() throws Exception {
        String id = alimentacao.getId().toString();
        mockMvc.perform(novembro("resumo").param("categoriaId", id))
                .andExpect(jsonPath("$.categoriaId").value(alimentacao.getId().intValue()))
                .andExpect(jsonPath("$.totalDespesas").value(350.75))
                .andExpect(jsonPath("$.quantidadeDespesas").value(2))
                .andExpect(jsonPath("$.totalReceitas").value(0));
        mockMvc.perform(novembro("categorias").param("categoriaId", id))
                .andExpect(jsonPath("$.despesas.length()").value(1))
                .andExpect(jsonPath("$.despesas[0].percentual").value(100.0));
        mockMvc.perform(novembro("movimentacoes").param("categoriaId", id))
                .andExpect(jsonPath("$.totalItens").value(2));
        mockMvc.perform(novembro("comparacao").param("categoriaId", id))
                .andExpect(jsonPath("$.referencia.totalDespesas").value(240.60))
                .andExpect(jsonPath("$.referencia.totalReceitas").value(0));
    }

    @Test
    void tipoECategoriaIncompativeisDaoResultadoVazioSemErro() throws Exception {
        mockMvc.perform(novembro("resumo").param("tipo", "RECEITA").param("categoriaId", alimentacao.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReceitas").value(0))
                .andExpect(jsonPath("$.totalDespesas").value(0));
        mockMvc.perform(novembro("categorias").param("tipo", "RECEITA").param("categoriaId", alimentacao.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.receitas").isEmpty())
                .andExpect(jsonPath("$.despesas").isEmpty());
    }

    @Test
    void categoriaInexistenteETipoInvalido() throws Exception {
        for (String secao : new String[] {"resumo", "categorias", "movimentacoes", "comparacao"}) {
            mockMvc.perform(novembro(secao).param("categoriaId", "999999"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("CATEGORIA_NAO_ENCONTRADA"));
            mockMvc.perform(novembro(secao).param("tipo", "XYZ"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("TIPO_INVALIDO"));
        }
    }
}
