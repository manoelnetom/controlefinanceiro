package br.com.controlefinanceiro.dto;

/** Mensagens de validação compartilhadas pelos DTOs de entrada (evita duplicação). */
public final class MensagensValidacao {

    public static final String NOME_OBRIGATORIO = "O nome da categoria é obrigatório.";
    public static final String NOME_TAMANHO = "O nome deve ter no máximo 100 caracteres.";
    public static final String TIPO_OBRIGATORIO = "O tipo da categoria é obrigatório.";
    public static final String DESCRICAO_TAMANHO = "A descrição deve ter no máximo 255 caracteres.";

    private MensagensValidacao() {
    }
}
