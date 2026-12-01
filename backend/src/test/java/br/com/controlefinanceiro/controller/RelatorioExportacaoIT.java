package br.com.controlefinanceiro.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.exportacao.FormatoBrasileiro;
import com.jayway.jsonpath.JsonPath;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** US6 — Exportações CSV/PDF com os mesmos valores da tela (critério 10, SC-004). */
class RelatorioExportacaoIT extends RelatorioITBase {

    @BeforeEach
    void dados() {
        criarMassaDoQuickstart();
    }

    private static MockHttpServletRequestBuilder novembro(String caminho, String... filtros) {
        MockHttpServletRequestBuilder requisicao = get("/api/relatorios/" + caminho)
                .param("dataInicio", "2026-11-01").param("dataFim", "2026-11-30");
        for (int i = 0; i < filtros.length; i += 2) {
            requisicao.param(filtros[i], filtros[i + 1]);
        }
        return requisicao;
    }

    private List<String> csv(String secao, String... filtros) throws Exception {
        MvcResult resultado = mockMvc.perform(novembro("exportacao.csv", filtros).param("secao", secao))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"relatorio-" + secao + "-2026-11-01_2026-11-30.csv\""))
                .andReturn();
        byte[] bytes = resultado.getResponse().getContentAsByteArray();
        assertThat(bytes[0]).isEqualTo((byte) 0xEF);
        return List.of(new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8).split("\r\n"));
    }

    private String json(String caminho, String... filtros) throws Exception {
        return mockMvc.perform(novembro(caminho, filtros)).andReturn().getResponse().getContentAsString();
    }

    private static String csvNumero(Object valor) {
        return FormatoBrasileiro.numeroCsv(new BigDecimal(valor.toString()));
    }

    private static String[][] combinacoesDeFiltros(String idAlimentacao) {
        return new String[][] {{}, {"tipo", "DESPESA"}, {"categoriaId", idAlimentacao}};
    }

    @Test
    void criterio10_csvDeResumoIgualAoJson() throws Exception {
        for (String[] filtros : combinacoesDeFiltros(alimentacao.getId().toString())) {
            String resumo = json("resumo", filtros);
            assertThat(csv("resumo", filtros)).contains(
                    "Período;01/11/2026 a 30/11/2026",
                    "Total de receitas;" + csvNumero(JsonPath.read(resumo, "$.totalReceitas")),
                    "Total de despesas;" + csvNumero(JsonPath.read(resumo, "$.totalDespesas")),
                    "Saldo;" + csvNumero(JsonPath.read(resumo, "$.saldo")),
                    "Quantidade de receitas;" + JsonPath.read(resumo, "$.quantidadeReceitas"),
                    "Quantidade de despesas;" + JsonPath.read(resumo, "$.quantidadeDespesas"));
        }
        assertThat(csv("resumo", "tipo", "DESPESA", "categoriaId", alimentacao.getId().toString()))
                .contains("Filtros;Tipo: Despesas · Categoria: Alimentação");
    }

    @Test
    void criterio10_csvDeCategoriasIgualAoJson() throws Exception {
        for (String[] filtros : combinacoesDeFiltros(alimentacao.getId().toString())) {
            String categorias = json("categorias", filtros);
            List<String> esperado = new ArrayList<>();
            esperado.add("Tipo;Categoria;Valor;Quantidade;Percentual");
            for (String[] tipo : new String[][] {{"despesas", "Despesa"}, {"receitas", "Receita"}}) {
                List<Map<String, Object>> linhas = JsonPath.read(categorias, "$." + tipo[0]);
                for (Map<String, Object> linha : linhas) {
                    esperado.add(tipo[1] + ";" + linha.get("nome") + ";" + csvNumero(linha.get("valor")) + ";"
                            + linha.get("quantidade") + ";"
                            + FormatoBrasileiro.percentual(new BigDecimal(linha.get("percentual").toString())));
                }
            }
            assertThat(csv("categorias", filtros)).containsExactlyElementsOf(esperado);
        }
        assertThat(csv("categorias")).contains("Despesa;Moradia;1200,00;1;77,4");
    }

    @Test
    void criterio10_csvDeMovimentacoesIgualAoDetalhamento() throws Exception {
        for (String[] filtros : combinacoesDeFiltros(alimentacao.getId().toString())) {
            String pagina = json("movimentacoes", filtros);
            List<Map<String, Object>> itens = JsonPath.read(pagina, "$.itens");
            List<String> linhas = csv("movimentacoes", filtros);
            assertThat(linhas).hasSize(itens.size() + 1);
            for (int i = 0; i < itens.size(); i++) {
                assertThat(linhas.get(i + 1)).endsWith(";" + csvNumero(itens.get(i).get("valor")));
            }
        }
        assertThat(csv("movimentacoes"))
                .contains("18/11/2026;\"Padaria; \"\"café\"\"\";Alimentação;Despesa;150,00");
    }

    @Test
    void criterio10_pdfComOsValoresDaTela() throws Exception {
        String resumo = json("resumo");
        MvcResult resultado = mockMvc.perform(novembro("exportacao.pdf")
                        .param("referenciaInicio", "2026-10-02").param("referenciaFim", "2026-10-31"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"relatorio-2026-11-01_2026-11-30.pdf\""))
                .andReturn();
        String texto = texto(resultado.getResponse().getContentAsByteArray());
        assertThat(texto).contains("Relatório financeiro", "01/11/2026 a 30/11/2026",
                FormatoBrasileiro.moeda(new BigDecimal(JsonPath.read(resumo, "$.totalReceitas").toString())),
                FormatoBrasileiro.moeda(new BigDecimal(JsonPath.read(resumo, "$.totalDespesas").toString())),
                FormatoBrasileiro.moeda(new BigDecimal(JsonPath.read(resumo, "$.saldo").toString())),
                "Moradia", "77,4%", "Comparação entre períodos", "+R$ 490,35", "+13,0%", "Supermercado");
    }

    @Test
    void pdfFiltradoEPeriodoVazio() throws Exception {
        String filtrado = texto(mockMvc.perform(novembro("exportacao.pdf", "categoriaId", alimentacao.getId().toString()))
                .andReturn().getResponse().getContentAsByteArray());
        assertThat(filtrado).contains("Categoria: Alimentação", "R$ 350,75").doesNotContain("Moradia", "Salário");

        String vazio = texto(mockMvc.perform(get("/api/relatorios/exportacao.pdf")
                        .param("dataInicio", "2030-01-01").param("dataFim", "2030-01-31"))
                .andReturn().getResponse().getContentAsByteArray());
        assertThat(vazio).contains("Nenhuma movimentação no período.", "R$ 0,00");
    }

    @Test
    void errosDeExportacao() throws Exception {
        mockMvc.perform(novembro("exportacao.csv").param("secao", "graficos"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("REQUISICAO_INVALIDA"))
                .andExpect(jsonPath("$.detail").value("Seção inválida. Valores aceitos: resumo, categorias, movimentacoes."));
        mockMvc.perform(novembro("exportacao.csv"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                .andExpect(jsonPath("$.erros[0].campo").value("secao"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("A seção é obrigatória."));
        for (String caminho : new String[] {"exportacao.csv", "exportacao.pdf"}) {
            mockMvc.perform(get("/api/relatorios/" + caminho).param("dataFim", "2026-11-30").param("secao", "resumo"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.erros[0].campo").value("dataInicio"));
            mockMvc.perform(get("/api/relatorios/" + caminho).param("dataInicio", "2026-12-01")
                            .param("dataFim", "2026-11-01").param("secao", "resumo"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("PERIODO_INVALIDO"));
        }
    }

    private static String texto(byte[] pdf) throws Exception {
        PdfReader leitor = new PdfReader(pdf);
        PdfTextExtractor extrator = new PdfTextExtractor(leitor);
        StringBuilder texto = new StringBuilder();
        for (int pagina = 1; pagina <= leitor.getNumberOfPages(); pagina++) {
            texto.append(extrator.getTextFromPage(pagina)).append('\n');
        }
        return texto.toString();
    }
}
