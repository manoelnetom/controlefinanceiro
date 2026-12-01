package br.com.controlefinanceiro.dto;

import br.com.controlefinanceiro.model.TipoMovimentacao;
import jakarta.validation.constraints.NotBlank;

/**
 * Dados de alteração: apenas nome e descrição podem mudar. O {@code tipo} é opcional e só é
 * aceito se for igual ao atual (FR-012); se diferente, a alteração é recusada.
 */
public record CategoriaAlteracaoRequest(
        @NotBlank(message = MensagensValidacao.NOME_OBRIGATORIO)
        @TamanhoMaximoSemEspacos(max = 100, message = MensagensValidacao.NOME_TAMANHO)
        String nome,

        @TamanhoMaximoSemEspacos(max = 255, message = MensagensValidacao.DESCRICAO_TAMANHO)
        String descricao,

        TipoMovimentacao tipo) {
}
