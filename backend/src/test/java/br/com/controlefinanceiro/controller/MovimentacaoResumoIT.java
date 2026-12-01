package br.com.controlefinanceiro.controller;

import static org.hamcrest.Matchers.closeTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.IntegrationTestBase;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/** US3 — Resumo financeiro do período (critérios de aceitação 13, 14 e 15). */
class MovimentacaoResumoIT extends IntegrationTestBase {

    private Categoria salario;
    private Categoria alimentacao;

    @BeforeEach
    void criarDados() {
        salario = salvarCategoria("Salário", TipoMovimentacao.RECEITA, null);
        alimentacao = salvarCategoria("Alimentação", TipoMovimentacao.DESPESA, null);
        salvarMovimentacao("Salário de novembro", "5000.00", LocalDate.of(2026, 11, 5), salario);
        salvarMovimentacao("Freela", "800.50", LocalDate.of(2026, 11, 20), salario);
        salvarMovimentacao("Supermercado", "350.75", LocalDate.of(2026, 11, 10), alimentacao);
        salvarMovimentacao("Aluguel", "1200.00", LocalDate.of(2026, 11, 1), alimentacao);
        salvarMovimentacao("Lanche", "99.90", LocalDate.of(2026, 10, 31), alimentacao);
    }

    private ResultActions resumo(String dataInicio, String dataFim) throws Exception {
        var requisicao = get("/api/movimentacoes/resumo");
        if (dataInicio != null) {
            requisicao.param("dataInicio", dataInicio);
        }
        if (dataFim != null) {
            requisicao.param("dataFim", dataFim);
        }
        return mockMvc.perform(requisicao);
    }

    private static org.hamcrest.Matcher<Double> exatamente(String valor) {
        return closeTo(new BigDecimal(valor).doubleValue(), 0.0);
    }

    @Test
    void criterios13a15_totaisESaldoDoPeriodo() throws Exception {
        resumo("2026-11-01", "2026-11-30")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataInicio").value("2026-11-01"))
                .andExpect(jsonPath("$.dataFim").value("2026-11-30"))
                .andExpect(jsonPath("$.totalReceitas", exatamente("5800.50")))
                .andExpect(jsonPath("$.totalDespesas", exatamente("1550.75")))
                .andExpect(jsonPath("$.saldo", exatamente("4249.75")));
    }

    @Test
    void periodoSemMovimentacoesRetornaZerosENaoNulos() throws Exception {
        resumo("2030-01-01", "2030-01-31")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReceitas", exatamente("0")))
                .andExpect(jsonPath("$.totalDespesas", exatamente("0")))
                .andExpect(jsonPath("$.saldo", exatamente("0")));
    }

    @Test
    void somaDeCentavosEhExata() throws Exception {
        salvarMovimentacao("Troco 1", "0.10", LocalDate.of(2027, 1, 5), salario);
        salvarMovimentacao("Troco 2", "0.20", LocalDate.of(2027, 1, 6), salario);

        resumo("2027-01-01", "2027-01-31")
                .andExpect(jsonPath("$.totalReceitas").value(0.30))
                .andExpect(jsonPath("$.saldo").value(0.30));
    }

    @Test
    void saldoNegativoQuandoDespesasSuperamReceitas() throws Exception {
        resumo("2026-10-01", "2026-10-31")
                .andExpect(jsonPath("$.totalReceitas", exatamente("0")))
                .andExpect(jsonPath("$.totalDespesas", exatamente("99.90")))
                .andExpect(jsonPath("$.saldo", exatamente("-99.90")));
    }

    @Test
    void semPeriodoConsideraTodoOHistorico() throws Exception {
        resumo(null, null)
                .andExpect(jsonPath("$.dataInicio").isEmpty())
                .andExpect(jsonPath("$.dataFim").isEmpty())
                .andExpect(jsonPath("$.totalDespesas", exatamente("1650.65")))
                .andExpect(jsonPath("$.saldo", exatamente("4149.85")));
    }

    @Test
    void periodoAbertoComApenasUmLimite() throws Exception {
        resumo("2026-11-10", null).andExpect(jsonPath("$.totalDespesas", exatamente("350.75")));
        resumo(null, "2026-10-31").andExpect(jsonPath("$.totalDespesas", exatamente("99.90")));
    }

    @Test
    void recusaPeriodoInvalido() throws Exception {
        resumo("2026-12-01", "2026-11-01")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("PERIODO_INVALIDO"));
    }
}
