package br.com.controlefinanceiro.dto;

import br.com.controlefinanceiro.model.TipoMovimentacao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CategoriaCriacaoRequest(
        @NotBlank(message = MensagensValidacao.NOME_OBRIGATORIO)
        @TamanhoMaximoSemEspacos(max = 100, message = MensagensValidacao.NOME_TAMANHO)
        String nome,

        @NotNull(message = MensagensValidacao.TIPO_OBRIGATORIO)
        TipoMovimentacao tipo,

        @TamanhoMaximoSemEspacos(max = 255, message = MensagensValidacao.DESCRICAO_TAMANHO)
        String descricao) {
}
