package br.com.controlefinanceiro.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.IntegrationTestBase;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.RequestBuilder;

/** SC-005: listagem e filtro em até 1 segundo com 500 categorias cadastradas. */
class CategoriaDesempenhoIT extends IntegrationTestBase {

    private static final Duration LIMITE = Duration.ofSeconds(1);

    @Test
    void listagemEFiltroRespondemEmAte1SegundoCom500Categorias() throws Exception {
        List<Categoria> categorias = new ArrayList<>();
        for (int i = 1; i <= 250; i++) {
            categorias.add(new Categoria("Receita " + i, TipoMovimentacao.RECEITA, "Descrição " + i));
            categorias.add(new Categoria("Despesa " + i, TipoMovimentacao.DESPESA, "Descrição " + i));
        }
        categoriaRepository.saveAll(categorias);

        mockMvc.perform(get("/api/categorias")).andExpect(status().isOk()); // aquecimento

        assertThat(medir(get("/api/categorias"))).isLessThan(LIMITE);
        assertThat(medir(get("/api/categorias").param("tipo", "DESPESA"))).isLessThan(LIMITE);
    }

    private Duration medir(RequestBuilder requisicao) throws Exception {
        long inicio = System.nanoTime();
        mockMvc.perform(requisicao).andExpect(status().isOk());
        return Duration.ofNanos(System.nanoTime() - inicio);
    }
}
