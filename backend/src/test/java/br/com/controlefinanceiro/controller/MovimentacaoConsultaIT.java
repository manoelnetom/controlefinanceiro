package br.com.controlefinanceiro.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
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

/** US2 — Consultar e filtrar o histórico (critérios de aceitação 6, 7, 10, 11 e 12). */
class MovimentacaoConsultaIT extends IntegrationTestBase {

    private Categoria salario;
    private Categoria alimentacao;
    private Movimentacao supermercado;

    @BeforeEach
    void criarDados() {
        salario = salvarCategoria("Salário", TipoMovimentacao.RECEITA, null);
        alimentacao = salvarCategoria("Alimentação", TipoMovimentacao.DESPESA, null);
        Categoria transporte = salvarCategoria("Transporte", TipoMovimentacao.DESPESA, null);
        salvarMovimentacao("Lanche", "99.90", LocalDate.of(2026, 10, 31), alimentacao);
        salvarMovimentacao("Aluguel", "1200.00", LocalDate.of(2026, 11, 1), transporte);
        salvarMovimentacao("Salário de novembro", "5000.00", LocalDate.of(2026, 11, 5), salario);
        supermercado = salvarMovimentacao("Supermercado", "350.75", LocalDate.of(2026, 11, 10), alimentacao);
        salvarMovimentacao("Freela", "800.50", LocalDate.of(2026, 11, 20), salario);
        salvarMovimentacao("Padaria", "15.00", LocalDate.of(2026, 11, 30), alimentacao);
        salvarMovimentacao("Combustível", "200.00", LocalDate.of(2026, 12, 1), transporte);
    }

    @Test
    void criterio6_listaTodasEmOrdemCronologicaDecrescente() throws Exception {
        mockMvc.perform(get("/api/movimentacoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(7)))
                .andExpect(jsonPath("$[*].data", contains("2026-12-01", "2026-11-30", "2026-11-20", "2026-11-10",
                        "2026-11-05", "2026-11-01", "2026-10-31")))
                .andExpect(jsonPath("$[3].descricao").value("Supermercado"))
                .andExpect(jsonPath("$[3].valor").value(350.75))
                .andExpect(jsonPath("$[3].tipo").value("DESPESA"))
                .andExpect(jsonPath("$[3].categoriaNome").value("Alimentação"));
    }

    @Test
    void mesmaDataMostraPrimeiroARegistradaPorUltimo() throws Exception {
        salvarMovimentacao("Primeira do dia", "1.00", LocalDate.of(2026, 12, 15), alimentacao);
        salvarMovimentacao("Segunda do dia", "2.00", LocalDate.of(2026, 12, 15), alimentacao);

        mockMvc.perform(get("/api/movimentacoes"))
                .andExpect(jsonPath("$[0].descricao").value("Segunda do dia"))
                .andExpect(jsonPath("$[1].descricao").value("Primeira do dia"));
    }

    @Test
    void criterio7_consultaPorIdentificador() throws Exception {
        mockMvc.perform(get("/api/movimentacoes/{id}", supermercado.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(supermercado.getId()))
                .andExpect(jsonPath("$.descricao").value("Supermercado"))
                .andExpect(jsonPath("$.data").value("2026-11-10"))
                .andExpect(jsonPath("$.categoriaId").value(alimentacao.getId()))
                .andExpect(jsonPath("$.categoriaNome").value("Alimentação"));

        mockMvc.perform(get("/api/movimentacoes/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("MOVIMENTACAO_NAO_ENCONTRADA"))
                .andExpect(jsonPath("$.detail").value("Movimentação com identificador 999999 não encontrada."));
    }

    @Test
    void criterio10_filtraPorTipo() throws Exception {
        mockMvc.perform(get("/api/movimentacoes").param("tipo", "DESPESA"))
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[*].tipo", everyItem(is("DESPESA"))));
    }

    @Test
    void criterio11_filtraPorCategoria() throws Exception {
        mockMvc.perform(get("/api/movimentacoes").param("categoriaId", alimentacao.getId().toString()))
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].categoriaNome", everyItem(is("Alimentação"))));
    }

    @Test
    void criterio12_filtraPorPeriodoIncluindoOsLimites() throws Exception {
        mockMvc.perform(get("/api/movimentacoes").param("dataInicio", "2026-11-01").param("dataFim", "2026-11-30"))
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[*].data", contains("2026-11-30", "2026-11-20", "2026-11-10", "2026-11-05",
                        "2026-11-01")));
    }

    @Test
    void aceitaPeriodoAberto() throws Exception {
        mockMvc.perform(get("/api/movimentacoes").param("dataInicio", "2026-11-30"))
                .andExpect(jsonPath("$", hasSize(2)));
        mockMvc.perform(get("/api/movimentacoes").param("dataFim", "2026-11-01"))
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void combinaTipoCategoriaEPeriodo() throws Exception {
        mockMvc.perform(get("/api/movimentacoes").param("tipo", "DESPESA")
                        .param("categoriaId", alimentacao.getId().toString())
                        .param("dataInicio", "2026-11-01").param("dataFim", "2026-11-30"))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].descricao", contains("Padaria", "Supermercado")));
    }

    @Test
    void recusaFiltrosInvalidos() throws Exception {
        mockMvc.perform(get("/api/movimentacoes").param("dataInicio", "2026-12-01").param("dataFim", "2026-11-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("PERIODO_INVALIDO"));
        mockMvc.perform(get("/api/movimentacoes").param("categoriaId", "999999"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CATEGORIA_NAO_ENCONTRADA"));
        mockMvc.perform(get("/api/movimentacoes").param("tipo", "XYZ"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("TIPO_INVALIDO"));
        mockMvc.perform(get("/api/movimentacoes").param("dataInicio", "31-12-2026"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("REQUISICAO_INVALIDA"))
                .andExpect(jsonPath("$.detail").value("O parâmetro 'dataInicio' deve ser uma data no formato AAAA-MM-DD."));
    }

    @Test
    void resultadoVazioRetornaListaVazia() throws Exception {
        mockMvc.perform(get("/api/movimentacoes").param("dataInicio", "2030-01-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void renomearCategoriaRefleteNaListagem() throws Exception {
        mockMvc.perform(put("/api/categorias/{id}", alimentacao.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"Mercado e feira\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/movimentacoes/{id}", supermercado.getId()))
                .andExpect(jsonPath("$.categoriaNome").value("Mercado e feira"));
    }
}
