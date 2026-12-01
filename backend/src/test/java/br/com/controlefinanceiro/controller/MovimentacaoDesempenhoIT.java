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

/** SC-005: com 5.000 movimentações, lista filtrada e resumo em até 2 segundos. */
class MovimentacaoDesempenhoIT extends IntegrationTestBase {

    private static final Duration LIMITE = Duration.ofSeconds(2);

    @Test
    void listaFiltradaEResumoEmAte2SegundosCom5000Movimentacoes() throws Exception {
        List<Categoria> categorias = List.of(
                salvarCategoria("Salário", TipoMovimentacao.RECEITA, null),
                salvarCategoria("Freelance", TipoMovimentacao.RECEITA, null),
                salvarCategoria("Alimentação", TipoMovimentacao.DESPESA, null),
                salvarCategoria("Transporte", TipoMovimentacao.DESPESA, null));
        List<Movimentacao> movimentacoes = new ArrayList<>();
        LocalDate inicio = LocalDate.of(2025, 1, 1);
        for (int i = 0; i < 5000; i++) {
            Categoria categoria = categorias.get(i % categorias.size());
            movimentacoes.add(new Movimentacao("Lançamento " + i, new BigDecimal("10.00").add(BigDecimal.valueOf(i, 2)),
                    inicio.plusDays(i % 730), categoria.getTipo(), categoria));
        }
        movimentacaoRepository.saveAll(movimentacoes);

        mockMvc.perform(get("/api/movimentacoes")).andExpect(status().isOk()); // aquecimento

        assertThat(medir(get("/api/movimentacoes").param("tipo", "DESPESA")
                .param("dataInicio", "2025-06-01").param("dataFim", "2026-05-31"))).isLessThan(LIMITE);
        assertThat(medir(get("/api/movimentacoes"))).isLessThan(LIMITE);
        assertThat(medir(get("/api/movimentacoes/resumo"))).isLessThan(LIMITE);
        assertThat(medir(get("/api/movimentacoes/resumo")
                .param("dataInicio", "2025-06-01").param("dataFim", "2026-05-31"))).isLessThan(LIMITE);
    }

    private Duration medir(RequestBuilder requisicao) throws Exception {
        long inicio = System.nanoTime();
        mockMvc.perform(requisicao).andExpect(status().isOk());
        return Duration.ofNanos(System.nanoTime() - inicio);
    }
}
