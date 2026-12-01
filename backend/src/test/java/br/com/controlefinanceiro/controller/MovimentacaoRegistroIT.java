package br.com.controlefinanceiro.controller;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.IntegrationTestBase;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import org.springframework.dao.DataIntegrityViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** US1 — Registrar receitas e despesas (critérios de aceitação 1 a 5). */
class MovimentacaoRegistroIT extends IntegrationTestBase {

    private Categoria salario;
    private Categoria alimentacao;

    @BeforeEach
    void criarCategorias() {
        salario = salvarCategoria("Salário", TipoMovimentacao.RECEITA, null);
        alimentacao = salvarCategoria("Alimentação", TipoMovimentacao.DESPESA, null);
    }

    private ResultActions postar(String json) throws Exception {
        return mockMvc.perform(post("/api/movimentacoes").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String json(String descricao, String valor, String data, String tipo, Long categoriaId) {
        return "{\"descricao\": %s, \"valor\": %s, \"data\": %s, \"tipo\": %s, \"categoriaId\": %s}".formatted(
                descricao == null ? "null" : "\"" + descricao + "\"", valor,
                data == null ? "null" : "\"" + data + "\"", tipo == null ? "null" : "\"" + tipo + "\"",
                categoriaId);
    }

    @Test
    void criterio1_registraReceitaComCategoriaDeReceita() throws Exception {
        postar(json("Salário de novembro", "5000.00", "2026-11-05", "RECEITA", salario.getId()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern(".*/api/movimentacoes/\\d+")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.descricao").value("Salário de novembro"))
                .andExpect(jsonPath("$.valor").value(5000.00))
                .andExpect(jsonPath("$.data").value("2026-11-05"))
                .andExpect(jsonPath("$.tipo").value("RECEITA"))
                .andExpect(jsonPath("$.categoriaId").value(salario.getId()))
                .andExpect(jsonPath("$.categoriaNome").value("Salário"));
    }

    @Test
    void criterio2_registraDespesaComCategoriaDeDespesa() throws Exception {
        postar(json("Supermercado", "350.75", "2026-11-10", "DESPESA", alimentacao.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.valor").value(350.75))
                .andExpect(jsonPath("$.categoriaNome").value("Alimentação"));
    }

    @ParameterizedTest
    @CsvSource({"0", "-10", "0.00"})
    void criterio3_recusaValorIgualOuMenorQueZero(String valor) throws Exception {
        postar(json("Supermercado", valor, "2026-11-10", "DESPESA", alimentacao.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                .andExpect(jsonPath("$.erros[0].campo").value("valor"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("O valor deve ser maior que zero."));
    }

    @ParameterizedTest
    @CsvSource({"10.555", "99999999999999.99"})
    void recusaValorComMaisDeDuasCasasOuAcimaDoMaximo(String valor) throws Exception {
        postar(json("Supermercado", valor, "2026-11-10", "DESPESA", alimentacao.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("valor"))
                .andExpect(jsonPath("$.erros[0].mensagem")
                        .value("O valor deve ter no máximo 13 dígitos inteiros e 2 casas decimais."));
    }

    @Test
    void aceitaOValorMaximo() throws Exception {
        postar(json("Imóvel", "9999999999999.99", "2026-11-10", "DESPESA", alimentacao.getId()))
                .andExpect(status().isCreated());
    }

    @Test
    void criterio4_recusaCategoriaInexistente() throws Exception {
        postar(json("Supermercado", "350.75", "2026-11-10", "DESPESA", 999999L))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CATEGORIA_NAO_ENCONTRADA"))
                .andExpect(jsonPath("$.detail").value("Categoria com identificador 999999 não encontrada."));
    }

    @Test
    void criterio5_recusaReceitaComCategoriaDeDespesaEViceVersa() throws Exception {
        postar(json("Venda", "100.00", "2026-11-10", "RECEITA", alimentacao.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CATEGORIA_INCOMPATIVEL"))
                .andExpect(jsonPath("$.detail").value("A categoria \"Alimentação\" é do tipo DESPESA e não pode "
                        + "ser usada em uma movimentação do tipo RECEITA."));

        postar(json("Mercado", "100.00", "2026-11-10", "DESPESA", salario.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CATEGORIA_INCOMPATIVEL"));
    }

    @Test
    void rn01_indicaCadaCampoObrigatorioAusente() throws Exception {
        postar("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                .andExpect(jsonPath("$.erros.length()").value(5))
                .andExpect(jsonPath("$.erros[?(@.campo == 'categoriaId')].mensagem").value("A categoria é obrigatória."))
                .andExpect(jsonPath("$.erros[?(@.campo == 'data')].mensagem").value("A data é obrigatória."))
                .andExpect(jsonPath("$.erros[?(@.campo == 'descricao')].mensagem").value("A descrição é obrigatória."))
                .andExpect(jsonPath("$.erros[?(@.campo == 'tipo')].mensagem")
                        .value("O tipo da movimentação é obrigatório."))
                .andExpect(jsonPath("$.erros[?(@.campo == 'valor')].mensagem").value("O valor é obrigatório."));
    }

    @Test
    void recusaDescricaoEmBrancoERemoveEspacosNasPontas() throws Exception {
        postar(json("   ", "10.00", "2026-11-10", "DESPESA", alimentacao.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].mensagem").value("A descrição é obrigatória."));

        postar(json("  Feira  ", "10.00", "2026-11-10", "DESPESA", alimentacao.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.descricao").value("Feira"));
    }

    @Test
    void recusaDescricaoAcimaDe255Caracteres() throws Exception {
        postar(json("d".repeat(256), "10.00", "2026-11-10", "DESPESA", alimentacao.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].mensagem").value("A descrição deve ter no máximo 255 caracteres."));
    }

    @Test
    void recusaDataInexistente() throws Exception {
        postar(json("Feira", "10.00", "2026-02-31", "DESPESA", alimentacao.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                .andExpect(jsonPath("$.erros[0].campo").value("data"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("Data inválida."));
    }

    @Test
    void recusaTipoInvalido() throws Exception {
        postar(json("Feira", "10.00", "2026-11-10", "XYZ", alimentacao.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("TIPO_INVALIDO"));
    }

    @Test
    void rn11_aceitaDataRetroativaEFutura() throws Exception {
        postar(json("Conta antiga", "10.00", "2026-03-15", "DESPESA", alimentacao.getId()))
                .andExpect(status().isCreated());
        postar(json("Aluguel", "10.00", "2027-01-10", "DESPESA", alimentacao.getId()))
                .andExpect(status().isCreated());
    }

    /** Garante as mensagens do PostgreSQL usadas pelo handler quando a categoria some em paralelo (T016c). */
    @Test
    void bancoRecusaMovimentacaoComCategoriaInexistente() {
        assertThatThrownBy(() -> jdbcTemplate.update("INSERT INTO movimentacao (descricao, valor, data, tipo, categoria_id) "
                + "VALUES ('Feira', 10.00, CURRENT_DATE, 'DESPESA', 999999)"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("fk_movimentacao_categoria")
                .hasMessageContaining("is not present");
    }
}
