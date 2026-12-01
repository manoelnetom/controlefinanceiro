package br.com.controlefinanceiro.exportacao;

import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Formatação pt-BR das exportações a partir de BigDecimal/LocalDate — nunca {@code double},
 * para preservar os centavos exatos (FR-016).
 */
public final class FormatoBrasileiro {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private FormatoBrasileiro() {
    }

    /** {@code 1234.5} → {@code R$ 1.234,50}; negativo → {@code -R$ 750,25}. */
    public static String moeda(BigDecimal valor) {
        String sinal = valor.signum() < 0 ? "-" : "";
        String[] partes = valor.abs().setScale(2, RoundingMode.HALF_UP).toPlainString().split("\\.");
        return sinal + "R$ " + agruparMilhares(partes[0]) + "," + partes[1];
    }

    /** Valor de planilha: {@code 1234.5} → {@code 1234,50} (sem R$ e sem separador de milhar). */
    public static String numeroCsv(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    /** {@code 77.4} → {@code 77,4}. */
    public static String percentual(BigDecimal valor) {
        return valor.setScale(1, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    public static String data(LocalDate data) {
        return DATA.format(data);
    }

    public static String dataHora(LocalDateTime dataHora) {
        return DATA_HORA.format(dataHora);
    }

    /** {@code 01/11/2026 a 30/11/2026}. */
    public static String periodo(LocalDate inicio, LocalDate fim) {
        return data(inicio) + " a " + data(fim);
    }

    public static String tipo(TipoMovimentacao tipo) {
        return tipo == TipoMovimentacao.RECEITA ? "Receita" : "Despesa";
    }

    /** {@code Tipo: Despesas · Categoria: Alimentação} ou {@code Sem filtros}. */
    public static String filtros(TipoMovimentacao tipo, String nomeCategoria) {
        List<String> partes = new ArrayList<>();
        if (tipo != null) {
            partes.add("Tipo: " + (tipo == TipoMovimentacao.RECEITA ? "Receitas" : "Despesas"));
        }
        if (nomeCategoria != null) {
            partes.add("Categoria: " + nomeCategoria);
        }
        return partes.isEmpty() ? "Sem filtros" : String.join(" · ", partes);
    }

    private static String agruparMilhares(String inteiro) {
        StringBuilder resultado = new StringBuilder();
        int inicio = inteiro.length() % 3 == 0 ? 3 : inteiro.length() % 3;
        resultado.append(inteiro, 0, inicio);
        for (int i = inicio; i < inteiro.length(); i += 3) {
            resultado.append('.').append(inteiro, i, i + 3);
        }
        return resultado.toString();
    }
}
