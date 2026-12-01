package br.com.controlefinanceiro.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** US2 — Receitas e despesas por categoria (SC-003). */
class RelatorioCategoriasIT extends RelatorioITBase {

    @BeforeEach
    void dados() {
        criarMassaDoQuickstart();
    }

    @Test
    void us2_novembro() throws Exception {
        mockMvc.perform(get("/api/relatorios/categorias").param("dataInicio", "2026-11-01").param("dataFim", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDespesas").value(1550.75))
                .andExpect(jsonPath("$.despesas[0].nome").value("Moradia"))
                .andExpect(jsonPath("$.despesas[0].valor").value(1200.00))
                .andExpect(jsonPath("$.despesas[0].quantidade").value(1))
                .andExpect(jsonPath("$.despesas[0].percentual").value(77.4))
                .andExpect(jsonPath("$.despesas[1].nome").value("Alimentação"))
                .andExpect(jsonPath("$.despesas[1].valor").value(350.75))
                .andExpect(jsonPath("$.despesas[1].quantidade").value(2))
                .andExpect(jsonPath("$.despesas[1].percentual").value(22.6))
                .andExpect(jsonPath("$.receitas[0].nome").value("Salário"))
                .andExpect(jsonPath("$.receitas[0].percentual").value(86.2))
                .andExpect(jsonPath("$.receitas[1].nome").value("Freelance"))
                .andExpect(jsonPath("$.receitas[1].percentual").value(13.8))
                .andExpect(jsonPath("$.receitas[0].categoriaId").value(salario.getId().intValue()));
    }

    @Test
    void sc003_somasConferemComOsTotais() throws Exception {
        String json = mockMvc.perform(get("/api/relatorios/categorias")
                        .param("dataInicio", "2026-01-01").param("dataFim", "2026-12-31"))
                .andReturn().getResponse().getContentAsString();
        for (String tipo : new String[] {"receitas", "despesas"}) {
            List<Number> valores = JsonPath.read(json, "$." + tipo + "[*].valor");
            List<Number> percentuais = JsonPath.read(json, "$." + tipo + "[*].percentual");
            BigDecimal soma = valores.stream().map(v -> new BigDecimal(v.toString())).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal total = new BigDecimal(JsonPath.read(json, "$.total" + (tipo.equals("receitas") ? "Receitas" : "Despesas")).toString());
            assertThat(soma).isEqualByComparingTo(total);
            assertThat(percentuais.stream().map(p -> new BigDecimal(p.toString())).reduce(BigDecimal.ZERO, BigDecimal::add))
                    .isEqualByComparingTo("100.0");
        }
    }

    @Test
    void empateDeValorOrdenaPorNome() throws Exception {
        Categoria lazer = salvarCategoria("Lazer", TipoMovimentacao.DESPESA, null);
        Categoria beleza = salvarCategoria("Beleza", TipoMovimentacao.DESPESA, null);
        salvarMovimentacao("Cinema", "75.00", LocalDate.of(2030, 1, 10), lazer);
        salvarMovimentacao("Salão", "75.00", LocalDate.of(2030, 1, 11), beleza);

        mockMvc.perform(get("/api/relatorios/categorias").param("dataInicio", "2030-01-01").param("dataFim", "2030-01-31"))
                .andExpect(jsonPath("$.despesas[0].nome").value("Beleza"))
                .andExpect(jsonPath("$.despesas[1].nome").value("Lazer"))
                .andExpect(jsonPath("$.despesas[0].percentual").value(50.0));
    }

    @Test
    void periodoSoComDespesasNaoTemReceitas() throws Exception {
        mockMvc.perform(get("/api/relatorios/categorias").param("dataInicio", "2026-12-01").param("dataFim", "2026-12-31"))
                .andExpect(jsonPath("$.receitas").isEmpty())
                .andExpect(jsonPath("$.totalReceitas").value(0))
                .andExpect(jsonPath("$.despesas[0].percentual").value(100.0));
    }

    @Test
    void categoriaRenomeadaUsaONomeAtual() throws Exception {
        moradia.alterar("Habitação", null);
        categoriaRepository.save(moradia);

        mockMvc.perform(get("/api/relatorios/categorias").param("dataInicio", "2026-11-01").param("dataFim", "2026-11-30"))
                .andExpect(jsonPath("$.despesas[0].nome").value("Habitação"));
    }
}
