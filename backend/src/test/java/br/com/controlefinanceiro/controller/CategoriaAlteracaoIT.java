package br.com.controlefinanceiro.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.controlefinanceiro.IntegrationTestBase;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** US3 — Alterar nome e descrição (critério de aceitação 7). */
class CategoriaAlteracaoIT extends IntegrationTestBase {

    private ResultActions alterar(Long id, String json) throws Exception {
        return mockMvc.perform(put("/api/categorias/{id}", id).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void criterio7_alteraNomeEDescricao() throws Exception {
        Categoria mercado = salvarCategoria("Mercado", TipoMovimentacao.DESPESA, null);

        alterar(mercado.getId(), """
                {"nome": "Supermercado", "descricao": "Compras do mês"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(mercado.getId()))
                .andExpect(jsonPath("$.nome").value("Supermercado"))
                .andExpect(jsonPath("$.descricao").value("Compras do mês"))
                .andExpect(jsonPath("$.tipo").value("DESPESA"));

        Categoria salva = categoriaRepository.findById(mercado.getId()).orElseThrow();
        assertThat(salva.getNome()).isEqualTo("Supermercado");
        assertThat(salva.getNomeNormalizado()).isEqualTo("supermercado");
    }

    @Test
    void recusaAlteracaoDoTipoSemAlterarOsDados() throws Exception {
        Categoria mercado = salvarCategoria("Mercado", TipoMovimentacao.DESPESA, null);

        alterar(mercado.getId(), """
                {"nome": "Supermercado", "tipo": "RECEITA"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("TIPO_IMUTAVEL"))
                .andExpect(jsonPath("$.detail").value("O tipo da categoria não pode ser alterado após a criação."));

        Categoria salva = categoriaRepository.findById(mercado.getId()).orElseThrow();
        assertThat(salva.getNome()).isEqualTo("Mercado");
        assertThat(salva.getTipo()).isEqualTo(TipoMovimentacao.DESPESA);
    }

    @Test
    void recusaRenomearParaNomeDeOutraCategoriaDoMesmoTipo() throws Exception {
        salvarCategoria("Lazer", TipoMovimentacao.DESPESA, null);
        Categoria viagem = salvarCategoria("Viagem", TipoMovimentacao.DESPESA, null);

        alterar(viagem.getId(), "{\"nome\": \"Lazer\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CATEGORIA_DUPLICADA"));
    }

    @Test
    void permiteMudarApenasACapitalizacaoDoProprioNome() throws Exception {
        Categoria lazer = salvarCategoria("Lazer", TipoMovimentacao.DESPESA, null);

        alterar(lazer.getId(), "{\"nome\": \"LAZER\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("LAZER"));
    }

    @Test
    void recusaNomeEmBranco() throws Exception {
        Categoria lazer = salvarCategoria("Lazer", TipoMovimentacao.DESPESA, null);

        alterar(lazer.getId(), "{\"nome\": \"   \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("O nome da categoria é obrigatório."));
    }

    @Test
    void categoriaInexistenteRetorna404() throws Exception {
        alterar(999999L, "{\"nome\": \"Qualquer\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("CATEGORIA_NAO_ENCONTRADA"));
    }

    @Test
    void limitesDeTamanhoNaAlteracaoConsideramOValorSemEspacos() throws Exception {
        Categoria lazer = salvarCategoria("Lazer", TipoMovimentacao.DESPESA, null);

        alterar(lazer.getId(), "{\"nome\": \" " + "n".repeat(100) + " \", \"descricao\": \" " + "d".repeat(255) + " \"}")
                .andExpect(status().isOk());

        alterar(lazer.getId(), "{\"nome\": \"Lazer\", \"descricao\": \" " + "d".repeat(256) + " \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].mensagem").value("A descrição deve ter no máximo 255 caracteres."));
    }
}
