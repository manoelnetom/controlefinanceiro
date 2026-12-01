package br.com.controlefinanceiro.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.Movimentacao;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** US4 — Detalhamento paginado (50 por página). */
class RelatorioMovimentacoesIT extends RelatorioITBase {

    @Test
    void cento_e_vinteMovimentacoesEmTresPaginas() throws Exception {
        Categoria mercado = salvarCategoria("Mercado", TipoMovimentacao.DESPESA, null);
        Categoria salarioExtra = salvarCategoria("Bônus", TipoMovimentacao.RECEITA, null);
        List<Movimentacao> lista = new ArrayList<>();
        for (int i = 0; i < 120; i++) {
            Categoria categoria = i % 3 == 0 ? salarioExtra : mercado;
            lista.add(new Movimentacao("Item " + i, new BigDecimal("1.25").add(BigDecimal.valueOf(i)),
                    LocalDate.of(2026, 11, 1).plusDays(i % 30), categoria.getTipo(), categoria));
        }
        movimentacaoRepository.saveAll(lista);

        BigDecimal receitas = BigDecimal.ZERO;
        BigDecimal despesas = BigDecimal.ZERO;
        int[] tamanhos = {50, 50, 20};
        String anterior = "9999-12-31";
        for (int pagina = 0; pagina < 3; pagina++) {
            String json = mockMvc.perform(get("/api/relatorios/movimentacoes").param("dataInicio", "2026-11-01")
                            .param("dataFim", "2026-11-30").param("pagina", String.valueOf(pagina)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.pagina").value(pagina))
                    .andExpect(jsonPath("$.tamanhoPagina").value(50))
                    .andExpect(jsonPath("$.totalItens").value(120))
                    .andExpect(jsonPath("$.totalPaginas").value(3))
                    .andExpect(jsonPath("$.itens.length()").value(tamanhos[pagina]))
                    .andReturn().getResponse().getContentAsString();
            List<String> datas = JsonPath.read(json, "$.itens[*].data");
            for (String data : datas) {
                assertThat(data).isLessThanOrEqualTo(anterior);
                anterior = data;
            }
            List<Number> valores = JsonPath.read(json, "$.itens[*].valor");
            List<String> tipos = JsonPath.read(json, "$.itens[*].tipo");
            for (int i = 0; i < valores.size(); i++) {
                BigDecimal valor = new BigDecimal(valores.get(i).toString());
                if (tipos.get(i).equals("RECEITA")) {
                    receitas = receitas.add(valor);
                } else {
                    despesas = despesas.add(valor);
                }
            }
        }
        String resumo = mockMvc.perform(get("/api/relatorios/resumo").param("dataInicio", "2026-11-01")
                .param("dataFim", "2026-11-30")).andReturn().getResponse().getContentAsString();
        assertThat(receitas).isEqualByComparingTo(JsonPath.read(resumo, "$.totalReceitas").toString());
        assertThat(despesas).isEqualByComparingTo(JsonPath.read(resumo, "$.totalDespesas").toString());
    }

    @Test
    void filtroDeCategoriaDoQuickstart() throws Exception {
        criarMassaDoQuickstart();
        mockMvc.perform(get("/api/relatorios/movimentacoes").param("dataInicio", "2026-11-01")
                        .param("dataFim", "2026-11-30").param("categoriaId", alimentacao.getId().toString()))
                .andExpect(jsonPath("$.totalItens").value(2))
                .andExpect(jsonPath("$.totalPaginas").value(1))
                .andExpect(jsonPath("$.itens[0].descricao").value("Padaria; \"café\""))
                .andExpect(jsonPath("$.itens[0].categoriaNome").value("Alimentação"))
                .andExpect(jsonPath("$.itens[1].descricao").value("Supermercado"));
    }

    @Test
    void periodoVazio() throws Exception {
        mockMvc.perform(get("/api/relatorios/movimentacoes").param("dataInicio", "2030-01-01").param("dataFim", "2030-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens").isEmpty())
                .andExpect(jsonPath("$.totalItens").value(0))
                .andExpect(jsonPath("$.totalPaginas").value(0));
    }

    @Test
    void paginaNegativaERecusada() throws Exception {
        mockMvc.perform(get("/api/relatorios/movimentacoes").param("dataInicio", "2026-11-01")
                        .param("dataFim", "2026-11-30").param("pagina", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                .andExpect(jsonPath("$.erros[0].campo").value("pagina"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("A página deve ser maior ou igual a zero."));
    }
}
