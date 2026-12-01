package br.com.controlefinanceiro.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** US1 — Resumo do período, consistência com a 002 (SC-002) e validação dos parâmetros (T009a). */
class RelatorioResumoIT extends RelatorioITBase {

    @Test
    void us1_cenario1_intervaloQueAtravessaMeses() throws Exception {
        Categoria receitas = salvarCategoria("Salário", TipoMovimentacao.RECEITA, null);
        Categoria despesas = salvarCategoria("Moradia", TipoMovimentacao.DESPESA, null);
        salvarMovimentacao("Salário", "5000.00", LocalDate.of(2026, 10, 5), receitas);
        salvarMovimentacao("Freela", "800.50", LocalDate.of(2026, 11, 20), receitas);
        salvarMovimentacao("Aluguel", "1200.00", LocalDate.of(2026, 11, 1), despesas);
        salvarMovimentacao("Mercado", "350.75", LocalDate.of(2026, 11, 10), despesas);
        salvarMovimentacao("Presentes", "99.90", LocalDate.of(2026, 12, 31), despesas);

        mockMvc.perform(get("/api/relatorios/resumo").param("dataInicio", "2026-10-15").param("dataFim", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataInicio").value("2026-10-15"))
                .andExpect(jsonPath("$.totalReceitas").value(800.50))
                .andExpect(jsonPath("$.quantidadeReceitas").value(1))
                .andExpect(jsonPath("$.totalDespesas").value(1550.75))
                .andExpect(jsonPath("$.quantidadeDespesas").value(2))
                .andExpect(jsonPath("$.saldo").value(-750.25));
    }

    @Test
    void sc002_igualAoResumoDaListagemSemFiltros() throws Exception {
        criarMassaDoQuickstart();
        String[][] periodos = {{"2026-10-15", "2026-11-30"}, {"2026-10-01", "2026-10-31"}, {"2026-01-01", "2026-12-31"},
                {"2026-11-18", "2026-11-18"}};
        for (String[] periodo : periodos) {
            String relatorio = mockMvc.perform(get("/api/relatorios/resumo")
                            .param("dataInicio", periodo[0]).param("dataFim", periodo[1]))
                    .andReturn().getResponse().getContentAsString();
            String resumo = mockMvc.perform(get("/api/movimentacoes/resumo")
                            .param("dataInicio", periodo[0]).param("dataFim", periodo[1]))
                    .andReturn().getResponse().getContentAsString();
            for (String campo : new String[] {"totalReceitas", "totalDespesas", "saldo"}) {
                assertThat(((Number) JsonPath.read(relatorio, "$." + campo)).doubleValue())
                        .as(campo + " em " + periodo[0])
                        .isEqualTo(((Number) JsonPath.read(resumo, "$." + campo)).doubleValue());
            }
        }
    }

    @Test
    void quickstart1_resumoComAMassaDeTeste() throws Exception {
        criarMassaDoQuickstart();
        mockMvc.perform(get("/api/relatorios/resumo").param("dataInicio", "2026-10-15").param("dataFim", "2026-11-30"))
                .andExpect(jsonPath("$.totalReceitas").value(5800.50))
                .andExpect(jsonPath("$.quantidadeReceitas").value(2))
                .andExpect(jsonPath("$.totalDespesas").value(1550.75))
                .andExpect(jsonPath("$.quantidadeDespesas").value(3))
                .andExpect(jsonPath("$.saldo").value(4249.75));
    }

    @Test
    void umUnicoDia() throws Exception {
        criarMassaDoQuickstart();
        mockMvc.perform(get("/api/relatorios/resumo").param("dataInicio", "2026-11-18").param("dataFim", "2026-11-18"))
                .andExpect(jsonPath("$.totalDespesas").value(150.00))
                .andExpect(jsonPath("$.quantidadeDespesas").value(1))
                .andExpect(jsonPath("$.quantidadeReceitas").value(0));
    }

    @Test
    void periodoSemMovimentacoesVemZerado() throws Exception {
        criarMassaDoQuickstart();
        mockMvc.perform(get("/api/relatorios/resumo").param("dataInicio", "2030-01-01").param("dataFim", "2030-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReceitas").value(0))
                .andExpect(jsonPath("$.totalDespesas").value(0))
                .andExpect(jsonPath("$.saldo").value(0))
                .andExpect(jsonPath("$.quantidadeReceitas").value(0))
                .andExpect(jsonPath("$.quantidadeDespesas").value(0));
    }

    @Test
    void periodoInvertidoERecusado() throws Exception {
        mockMvc.perform(get("/api/relatorios/resumo").param("dataInicio", "2026-12-01").param("dataFim", "2026-11-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("PERIODO_INVALIDO"))
                .andExpect(jsonPath("$.detail").value("A data inicial deve ser anterior ou igual à data final."));
    }

    @Test
    void dataAusenteIndicaOCampo() throws Exception {
        mockMvc.perform(get("/api/relatorios/resumo").param("dataFim", "2026-11-30"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                .andExpect(jsonPath("$.erros[0].campo").value("dataInicio"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("A data inicial é obrigatória."));
        mockMvc.perform(get("/api/relatorios/resumo").param("dataInicio", "2026-11-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("dataFim"))
                .andExpect(jsonPath("$.detail").value("A data final é obrigatória."));
    }

    @Test
    void dataMalFormatadaETipoInvalidoMantemOsCodigosDa002() throws Exception {
        mockMvc.perform(get("/api/relatorios/resumo").param("dataInicio", "01/11/2026").param("dataFim", "2026-11-30"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("REQUISICAO_INVALIDA"))
                .andExpect(jsonPath("$.detail").value("O parâmetro 'dataInicio' deve ser uma data no formato AAAA-MM-DD."));
        mockMvc.perform(get("/api/relatorios/resumo").param("dataInicio", "2026-11-01").param("dataFim", "2026-11-30")
                        .param("tipo", "XYZ"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("TIPO_INVALIDO"));
    }
}
