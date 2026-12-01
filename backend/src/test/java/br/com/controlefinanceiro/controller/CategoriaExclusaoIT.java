package br.com.controlefinanceiro.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.IntegrationTestBase;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/** US4 — Excluir categorias não utilizadas (critérios de aceitação 9 e 10). */
class CategoriaExclusaoIT extends IntegrationTestBase {

    @Test
    void criterio9_excluiCategoriaSemMovimentacoes() throws Exception {
        Categoria lazer = salvarCategoria("Lazer", TipoMovimentacao.DESPESA, null);

        mockMvc.perform(delete("/api/categorias/{id}", lazer.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/categorias/{id}", lazer.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void criterio10_recusaExcluirCategoriaComMovimentacoes() throws Exception {
        Categoria mercado = salvarCategoria("Mercado", TipoMovimentacao.DESPESA, null);
        salvarMovimentacao(mercado);

        mockMvc.perform(delete("/api/categorias/{id}", mercado.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CATEGORIA_EM_USO"))
                .andExpect(jsonPath("$.detail")
                        .value("A categoria \"Mercado\" possui movimentações associadas e não pode ser excluída."));

        assertThat(categoriaRepository.existsById(mercado.getId())).isTrue();
    }

    @Test
    void categoriaInexistenteRetorna404() throws Exception {
        mockMvc.perform(delete("/api/categorias/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("CATEGORIA_NAO_ENCONTRADA"));
    }

    @Test
    void bancoImpedeRemoverCategoriaReferenciada() {
        Categoria mercado = salvarCategoria("Mercado", TipoMovimentacao.DESPESA, null);
        salvarMovimentacao(mercado);

        assertThatThrownBy(() -> jdbcTemplate.update("DELETE FROM categoria WHERE id = ?", mercado.getId()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("fk_movimentacao_categoria");
    }
}
