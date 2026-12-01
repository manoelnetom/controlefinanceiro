package br.com.controlefinanceiro.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.IntegrationTestBase;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** US1 — Indicadores do mês, com consistência com o resumo financeiro da 002 (SC-002). */
class DashboardIndicadoresIT extends IntegrationTestBase {

    @BeforeEach
    void criarDados() {
        Categoria salario = salvarCategoria("Salário", TipoMovimentacao.RECEITA, null);
        Categoria alimentacao = salvarCategoria("Alimentação", TipoMovimentacao.DESPESA, null);
        Categoria moradia = salvarCategoria("Moradia", TipoMovimentacao.DESPESA, null);
        salvarMovimentacao("Salário de outubro", "5000.00", LocalDate.of(2026, 10, 5), salario);
        salvarMovimentacao("Feira", "240.60", LocalDate.of(2026, 10, 12), alimentacao);
        salvarMovimentacao("Aluguel de outubro", "1000.00", LocalDate.of(2026, 10, 1), moradia);
        salvarMovimentacao("Salário de novembro", "5000.00", LocalDate.of(2026, 11, 5), salario);
        salvarMovimentacao("Freela", "800.50", LocalDate.of(2026, 11, 20), salario);
        salvarMovimentacao("Supermercado", "350.75", LocalDate.of(2026, 11, 10), alimentacao);
        salvarMovimentacao("Aluguel", "1200.00", LocalDate.of(2026, 11, 1), moradia);
        salvarMovimentacao("Viagem", "900.00", LocalDate.of(2026, 9, 3), alimentacao);
    }

    @Test
    void us1_indicadoresDoMesComComparacao() throws Exception {
        mockMvc.perform(get("/api/dashboard/indicadores").param("mes", "2026-11"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mes").value("2026-11"))
                .andExpect(jsonPath("$.receitas.atual").value(5800.50))
                .andExpect(jsonPath("$.receitas.anterior").value(5000.00))
                .andExpect(jsonPath("$.receitas.variacaoPercentual").value(16.0))
                .andExpect(jsonPath("$.receitas.tendencia").value("ALTA"))
                .andExpect(jsonPath("$.receitas.favoravel").value(true))
                .andExpect(jsonPath("$.despesas.atual").value(1550.75))
                .andExpect(jsonPath("$.despesas.variacaoPercentual").value(25.0))
                .andExpect(jsonPath("$.despesas.favoravel").value(false))
                .andExpect(jsonPath("$.saldo.atual").value(4249.75))
                .andExpect(jsonPath("$.saldo.diferenca").value(490.35))
                .andExpect(jsonPath("$.saldo.favoravel").value(true));
    }

    @Test
    void sc002_valoresIguaisAoResumoFinanceiroDoMesmoPeriodo() throws Exception {
        for (String mes : new String[] {"2026-09", "2026-10", "2026-11", "2026-12"}) {
            YearMonth anoMes = YearMonth.parse(mes);
            String indicadores = mockMvc.perform(get("/api/dashboard/indicadores").param("mes", mes))
                    .andReturn().getResponse().getContentAsString();
            String resumo = mockMvc.perform(get("/api/movimentacoes/resumo")
                            .param("dataInicio", anoMes.atDay(1).toString())
                            .param("dataFim", anoMes.atEndOfMonth().toString()))
                    .andReturn().getResponse().getContentAsString();

            assertThat(((Number) JsonPath.read(indicadores, "$.receitas.atual")).doubleValue())
                    .isEqualTo(((Number) JsonPath.read(resumo, "$.totalReceitas")).doubleValue());
            assertThat(((Number) JsonPath.read(indicadores, "$.despesas.atual")).doubleValue())
                    .isEqualTo(((Number) JsonPath.read(resumo, "$.totalDespesas")).doubleValue());
            assertThat(((Number) JsonPath.read(indicadores, "$.saldo.atual")).doubleValue())
                    .isEqualTo(((Number) JsonPath.read(resumo, "$.saldo")).doubleValue());
        }
    }

    @Test
    void mesAnteriorVazioNaoTemBaseDeComparacao() throws Exception {
        mockMvc.perform(get("/api/dashboard/indicadores").param("mes", "2026-09"))
                .andExpect(jsonPath("$.despesas.atual").value(900.00))
                .andExpect(jsonPath("$.despesas.variacaoPercentual").isEmpty())
                .andExpect(jsonPath("$.receitas.variacaoPercentual").isEmpty());
    }

    @Test
    void saldoNegativo() throws Exception {
        mockMvc.perform(get("/api/dashboard/indicadores").param("mes", "2026-09"))
                .andExpect(jsonPath("$.saldo.atual").value(-900.00));
    }

    @Test
    void mesSemMovimentacoesRetornaZeros() throws Exception {
        mockMvc.perform(get("/api/dashboard/indicadores").param("mes", "2026-07"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.receitas.atual").value(0))
                .andExpect(jsonPath("$.despesas.atual").value(0))
                .andExpect(jsonPath("$.saldo.atual").value(0))
                .andExpect(jsonPath("$.saldo.diferenca").value(0));
    }

    @Test
    void semMesUsaOMesCorrente() throws Exception {
        mockMvc.perform(get("/api/dashboard/indicadores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mes").value(YearMonth.now().toString()));
    }

    @Test
    void us2_mesInvalidoEhRecusadoComMensagemDoFormato() throws Exception {
        for (String mes : new String[] {"2026-13", "11-2026"}) {
            mockMvc.perform(get("/api/dashboard/indicadores").param("mes", mes))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("REQUISICAO_INVALIDA"))
                    .andExpect(jsonPath("$.detail").value("O parâmetro 'mes' deve estar no formato AAAA-MM."));
        }
    }

    @Test
    void us2_mesFuturoEhPermitido() throws Exception {
        mockMvc.perform(get("/api/dashboard/indicadores").param("mes", "2030-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.receitas.atual").value(0));
    }
}
