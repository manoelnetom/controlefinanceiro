package br.com.controlefinanceiro.dto;

/** Mensagens de validação compartilhadas pelos DTOs de entrada (evita duplicação). */
public final class MensagensValidacao {

    public static final String NOME_OBRIGATORIO = "O nome da categoria é obrigatório.";
    public static final String NOME_TAMANHO = "O nome deve ter no máximo 100 caracteres.";
    public static final String TIPO_OBRIGATORIO = "O tipo da categoria é obrigatório.";
    public static final String DESCRICAO_TAMANHO = "A descrição deve ter no máximo 255 caracteres.";

    // Movimentações (002); o limite da descrição reutiliza DESCRICAO_TAMANHO.
    public static final String DESCRICAO_OBRIGATORIA = "A descrição é obrigatória.";
    public static final String VALOR_OBRIGATORIO = "O valor é obrigatório.";
    public static final String VALOR_POSITIVO = "O valor deve ser maior que zero.";
    public static final String VALOR_DIGITOS = "O valor deve ter no máximo 13 dígitos inteiros e 2 casas decimais.";
    public static final String DATA_OBRIGATORIA = "A data é obrigatória.";
    public static final String TIPO_MOVIMENTACAO_OBRIGATORIO = "O tipo da movimentação é obrigatório.";
    public static final String CATEGORIA_OBRIGATORIA = "A categoria é obrigatória.";

    private MensagensValidacao() {
    }
}
