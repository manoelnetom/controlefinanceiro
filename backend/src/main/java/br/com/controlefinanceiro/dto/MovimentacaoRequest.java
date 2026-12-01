package br.com.controlefinanceiro.dto;

import br.com.controlefinanceiro.model.TipoMovimentacao;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Dados de registro e de alteração de uma movimentação (mesmas validações — FR-014). */
public record MovimentacaoRequest(
        @NotBlank(message = MensagensValidacao.DESCRICAO_OBRIGATORIA)
        @TamanhoMaximoSemEspacos(max = 255, message = MensagensValidacao.DESCRICAO_TAMANHO)
        String descricao,

        @NotNull(message = MensagensValidacao.VALOR_OBRIGATORIO)
        @Positive(message = MensagensValidacao.VALOR_POSITIVO)
        @Digits(integer = 13, fraction = 2, message = MensagensValidacao.VALOR_DIGITOS)
        BigDecimal valor,

        @NotNull(message = MensagensValidacao.DATA_OBRIGATORIA)
        LocalDate data,

        @NotNull(message = MensagensValidacao.TIPO_MOVIMENTACAO_OBRIGATORIO)
        TipoMovimentacao tipo,

        @NotNull(message = MensagensValidacao.CATEGORIA_OBRIGATORIA)
        Long categoriaId) {
}
