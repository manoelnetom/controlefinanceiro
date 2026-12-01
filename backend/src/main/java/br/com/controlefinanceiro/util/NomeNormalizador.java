package br.com.controlefinanceiro.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Gera a forma canônica de um nome para comparação de duplicidade:
 * sem espaços nas pontas, sem acentos e em minúsculas (FR-005).
 */
public final class NomeNormalizador {

    private static final Pattern MARCAS_DIACRITICAS = Pattern.compile("\\p{M}+");

    private NomeNormalizador() {
    }

    public static String normalizar(String nome) {
        if (nome == null) {
            return null;
        }
        String decomposto = Normalizer.normalize(nome.trim(), Normalizer.Form.NFD);
        return MARCAS_DIACRITICAS.matcher(decomposto).replaceAll("").toLowerCase(Locale.ROOT);
    }
}
