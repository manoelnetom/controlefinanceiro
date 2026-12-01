package br.com.controlefinanceiro.controller;

import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.IntegrationTestBase;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** US1 — Cadastrar categorias (critérios de aceitação 1 a 4). */
class CategoriaCriacaoIT extends IntegrationTestBase {

    private ResultActions postar(String json) throws Exception {
        return mockMvc.perform(post("/api/categorias").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void criterio1_cadastraCategoriaDeReceita() throws Exception {
        postar("""
                {"nome": "Salário", "tipo": "RECEITA"}""")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.matchesPattern(".*/api/categorias/\\d+")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("Salário"))
                .andExpect(jsonPath("$.tipo").value("RECEITA"))
                .andExpect(jsonPath("$.descricao").doesNotExist());
    }

    @Test
    void criterio2_cadastraCategoriaDeDespesaComDescricao() throws Exception {
        postar("""
                {"nome": "Alimentação", "tipo": "DESPESA", "descricao": "Mercado e restaurantes"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("DESPESA"))
                .andExpect(jsonPath("$.descricao").value("Mercado e restaurantes"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"tipo\": \"DESPESA\"}",
            "{\"nome\": \"\", \"tipo\": \"DESPESA\"}",
            "{\"nome\": \"   \", \"tipo\": \"DESPESA\"}"
    })
    void criterio3_recusaCategoriaSemNome(String json) throws Exception {
        postar(json)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                .andExpect(jsonPath("$.erros[0].campo").value("nome"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("O nome da categoria é obrigatório."));
    }

    @Test
    void recusaNomeAcimaDe100Caracteres() throws Exception {
        postar("{\"nome\": \"" + "a".repeat(101) + "\", \"tipo\": \"DESPESA\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].mensagem").value("O nome deve ter no máximo 100 caracteres."));
    }

    @Test
    void recusaDescricaoAcimaDe255Caracteres() throws Exception {
        postar("{\"nome\": \"Lazer\", \"tipo\": \"DESPESA\", \"descricao\": \"" + "a".repeat(256) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("descricao"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("A descrição deve ter no máximo 255 caracteres."));
    }

    @Test
    void recusaCategoriaSemTipo() throws Exception {
        postar("{\"nome\": \"Lazer\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                .andExpect(jsonPath("$.erros[0].campo").value("tipo"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("O tipo da categoria é obrigatório."));
    }

    @Test
    void recusaTipoInvalido() throws Exception {
        postar("{\"nome\": \"Lazer\", \"tipo\": \"XYZ\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("TIPO_INVALIDO"))
                .andExpect(jsonPath("$.detail").value("Tipo inválido. Valores aceitos: RECEITA, DESPESA."));
    }

    @Test
    void criterio4_recusaCategoriaDuplicadaNoMesmoTipo() throws Exception {
        salvarCategoria("Alimentação", TipoMovimentacao.DESPESA, null);

        postar("{\"nome\": \" alimentacao \", \"tipo\": \"DESPESA\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CATEGORIA_DUPLICADA"))
                .andExpect(jsonPath("$.detail").value("Já existe uma categoria do tipo DESPESA com o nome \"alimentacao\"."))
                .andExpect(jsonPath("$.instance").value(endsWith("/api/categorias")));
    }

    @Test
    void recusaDuplicidadeQueDifereApenasNoAcento() throws Exception {
        salvarCategoria("Saúde", TipoMovimentacao.DESPESA, null);

        postar("{\"nome\": \"Saude\", \"tipo\": \"DESPESA\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CATEGORIA_DUPLICADA"));
    }

    @Test
    void aceitaMesmoNomeEmTipoDiferente() throws Exception {
        salvarCategoria("Investimentos", TipoMovimentacao.DESPESA, null);

        postar("{\"nome\": \"Investimentos\", \"tipo\": \"RECEITA\"}")
                .andExpect(status().isCreated());
    }

    @Test
    void limitesDeTamanhoConsideramOValorSemEspacosNasPontas() throws Exception {
        String nome = "n".repeat(100);
        String descricao = "d".repeat(255);
        postar("{\"nome\": \"  " + nome + "  \", \"tipo\": \"DESPESA\", \"descricao\": \"  " + descricao + "  \"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value(nome))
                .andExpect(jsonPath("$.descricao").value(descricao));
    }

    @Test
    void recusaNomeCom101CaracteresMesmoSemEspacos() throws Exception {
        postar("{\"nome\": \"  " + "n".repeat(101) + "  \", \"tipo\": \"DESPESA\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].mensagem").value("O nome deve ter no máximo 100 caracteres."));
    }
}
