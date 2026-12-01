package br.com.controlefinanceiro.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.IntegrationTestBase;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.Movimentacao;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.RequestBuilder;

/** SC-005: com 5.000 movimentações, relatório completo em até 2 s e cada exportação em até 5 s. */
class RelatorioDesempenhoIT extends IntegrationTestBase {

    private static final String INICIO = "2025-01-01";
    private static final String FIM = "2026-12-31";

    @Test
    void relatorioEExportacoesCom5000Movimentacoes() throws Exception {
        List<Categoria> categorias = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            categorias.add(salvarCategoria("Categoria " + i, i < 2 ? TipoMovimentacao.RECEITA : TipoMovimentacao.DESPESA,
                    null));
        }
        List<Movimentacao> movimentacoes = new ArrayList<>();
        LocalDate inicio = LocalDate.parse(INICIO);
        for (int i = 0; i < 5000; i++) {
            Categoria categoria = categorias.get(i % categorias.size());
            movimentacoes.add(new Movimentacao("Lançamento " + i, new BigDecimal("10.00").add(BigDecimal.valueOf(i, 2)),
                    inicio.plusDays(i % 730), categoria.getTipo(), categoria));
        }
        movimentacaoRepository.saveAll(movimentacoes);

        List<RequestBuilder> tela = List.of(periodo("resumo"), periodo("categorias"), periodo("comparacao"),
                periodo("movimentacoes"));
        List<RequestBuilder> exportacoes = List.of(periodo("exportacao.csv").param("secao", "movimentacoes"),
                periodo("exportacao.pdf").param("referenciaInicio", "2023-01-01").param("referenciaFim", "2024-12-31"));
        for (RequestBuilder requisicao : tela) {
            mockMvc.perform(requisicao).andExpect(status().isOk()); // aquecimento
        }
        for (RequestBuilder requisicao : exportacoes) {
            mockMvc.perform(requisicao).andExpect(status().isOk());
        }

        Duration total = Duration.ZERO;
        for (RequestBuilder requisicao : tela) {
            total = total.plus(medir(requisicao));
        }
        assertThat(total).isLessThan(Duration.ofSeconds(2));
        for (RequestBuilder requisicao : exportacoes) {
            assertThat(medir(requisicao)).isLessThan(Duration.ofSeconds(5));
        }
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder periodo(String caminho) {
        return get("/api/relatorios/" + caminho).param("dataInicio", INICIO).param("dataFim", FIM);
    }

    private Duration medir(RequestBuilder requisicao) throws Exception {
        long inicio = System.nanoTime();
        mockMvc.perform(requisicao).andExpect(status().isOk());
        return Duration.ofNanos(System.nanoTime() - inicio);
    }
}
