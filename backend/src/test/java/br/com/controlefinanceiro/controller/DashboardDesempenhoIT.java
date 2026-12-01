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

/** SC-004: com 5.000 movimentações, cada bloco em menos de 1 s e o dashboard inteiro em menos de 2 s. */
class DashboardDesempenhoIT extends IntegrationTestBase {

    @Test
    void dashboardCom5000Movimentacoes() throws Exception {
        List<Categoria> categorias = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            categorias.add(salvarCategoria("Categoria " + i, i < 2 ? TipoMovimentacao.RECEITA : TipoMovimentacao.DESPESA,
                    null));
        }
        List<Movimentacao> movimentacoes = new ArrayList<>();
        LocalDate inicio = LocalDate.of(2025, 1, 1);
        for (int i = 0; i < 5000; i++) {
            Categoria categoria = categorias.get(i % categorias.size());
            movimentacoes.add(new Movimentacao("Lançamento " + i, new BigDecimal("10.00").add(BigDecimal.valueOf(i, 2)),
                    inicio.plusDays(i % 730), categoria.getTipo(), categoria));
        }
        movimentacaoRepository.saveAll(movimentacoes);

        List<RequestBuilder> requisicoes = List.of(
                get("/api/dashboard/indicadores").param("mes", "2026-06"),
                get("/api/dashboard/evolucao").param("mes", "2026-06"),
                get("/api/dashboard/despesas-por-categoria").param("mes", "2026-06"),
                get("/api/movimentacoes").param("dataInicio", "2026-06-01").param("dataFim", "2026-06-30")
                        .param("limite", "5"));
        for (RequestBuilder requisicao : requisicoes) {
            mockMvc.perform(requisicao).andExpect(status().isOk()); // aquecimento
        }

        Duration total = Duration.ZERO;
        for (RequestBuilder requisicao : requisicoes) {
            Duration tempo = medir(requisicao);
            assertThat(tempo).isLessThan(Duration.ofSeconds(1));
            total = total.plus(tempo);
        }
        assertThat(total).isLessThan(Duration.ofSeconds(2));
    }

    private Duration medir(RequestBuilder requisicao) throws Exception {
        long inicio = System.nanoTime();
        mockMvc.perform(requisicao).andExpect(status().isOk());
        return Duration.ofNanos(System.nanoTime() - inicio);
    }
}
