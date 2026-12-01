package br.com.controlefinanceiro.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NomeNormalizadorTest {

    @Test
    void removeEspacosNasPontasAcentosEMaiusculas() {
        assertThat(NomeNormalizador.normalizar("  Saúde ")).isEqualTo("saude");
    }

    @ParameterizedTest
    @ValueSource(strings = {"SAÚDE", "saúde", "Saude", "saude", " Saúde"})
    void variacoesDeCapitalizacaoEAcentoGeramOMesmoValor(String nome) {
        assertThat(NomeNormalizador.normalizar(nome)).isEqualTo("saude");
    }

    @Test
    void removeCedilhaETil() {
        assertThat(NomeNormalizador.normalizar("Alimentação")).isEqualTo("alimentacao");
    }

    @Test
    void retornaNullQuandoEntradaNula() {
        assertThat(NomeNormalizador.normalizar(null)).isNull();
    }
}
