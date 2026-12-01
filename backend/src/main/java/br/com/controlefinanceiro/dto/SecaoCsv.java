package br.com.controlefinanceiro.dto;

import br.com.controlefinanceiro.exception.SecaoInvalidaException;
import java.util.Arrays;

/** Seção exportada em CSV — uma tabela por arquivo (Clarification Q2). */
public enum SecaoCsv {
    RESUMO("resumo"),
    CATEGORIAS("categorias"),
    MOVIMENTACOES("movimentacoes");

    private final String parametro;

    SecaoCsv(String parametro) {
        this.parametro = parametro;
    }

    public String parametro() {
        return parametro;
    }

    public static SecaoCsv fromParametro(String valor) {
        return Arrays.stream(values())
                .filter(secao -> secao.parametro.equals(valor))
                .findFirst()
                .orElseThrow(SecaoInvalidaException::new);
    }
}
