package br.com.controlefinanceiro.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.IntegrationTestBase;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import org.junit.jupiter.api.Test;

/** US2 — Consultar e filtrar categorias (critérios de aceitação 5, 6 e 8). */
class CategoriaConsultaIT extends IntegrationTestBase {

    private void cadastrarTresReceitasEQuatroDespesas() {
        salvarCategoria("Salário", TipoMovimentacao.RECEITA, null);
        salvarCategoria("Freelance", TipoMovimentacao.RECEITA, null);
        salvarCategoria("Aluguel recebido", TipoMovimentacao.RECEITA, null);
        salvarCategoria("Banco", TipoMovimentacao.DESPESA, null);
        salvarCategoria("Água", TipoMovimentacao.DESPESA, null);
        salvarCategoria("Mercado", TipoMovimentacao.DESPESA, null);
        salvarCategoria("Lazer", TipoMovimentacao.DESPESA, null);
    }

    @Test
    void criterio5_listaTodasEmOrdemAlfabeticaIgnorandoAcentos() throws Exception {
        cadastrarTresReceitasEQuatroDespesas();

        mockMvc.perform(get("/api/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(7)))
                .andExpect(jsonPath("$[*].nome", contains(
                        "Água", "Aluguel recebido", "Banco", "Freelance", "Lazer", "Mercado", "Salário")));
    }

    @Test
    void listaVaziaQuandoNaoHaCategorias() throws Exception {
        mockMvc.perform(get("/api/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void criterio8_filtraPorTipo() throws Exception {
        cadastrarTresReceitasEQuatroDespesas();

        mockMvc.perform(get("/api/categorias").param("tipo", "RECEITA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].tipo", everyItem(is("RECEITA"))));

        mockMvc.perform(get("/api/categorias").param("tipo", "DESPESA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[*].tipo", everyItem(is("DESPESA"))));
    }

    @Test
    void recusaFiltroComTipoInvalido() throws Exception {
        mockMvc.perform(get("/api/categorias").param("tipo", "XYZ"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("TIPO_INVALIDO"))
                .andExpect(jsonPath("$.detail").value("Tipo inválido. Valores aceitos: RECEITA, DESPESA."));
    }

    @Test
    void criterio6_consultaPorIdentificador() throws Exception {
        Categoria lazer = salvarCategoria("Lazer", TipoMovimentacao.DESPESA, "Cinema e passeios");

        mockMvc.perform(get("/api/categorias/{id}", lazer.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(lazer.getId()))
                .andExpect(jsonPath("$.nome").value("Lazer"))
                .andExpect(jsonPath("$.tipo").value("DESPESA"))
                .andExpect(jsonPath("$.descricao").value("Cinema e passeios"));
    }

    @Test
    void consultaPorIdentificadorInexistenteRetorna404() throws Exception {
        mockMvc.perform(get("/api/categorias/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("CATEGORIA_NAO_ENCONTRADA"))
                .andExpect(jsonPath("$.detail").value("Categoria com identificador 999999 não encontrada."));
    }

    @Test
    void rotaInexistenteRetornaProblemaEmPortugues() throws Exception {
        mockMvc.perform(get("/api/inexistente"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso não encontrado"))
                .andExpect(jsonPath("$.detail").value("Recurso não encontrado."))
                .andExpect(jsonPath("$.codigo").value("REQUISICAO_INVALIDA"));
    }
}
