package br.com.controlefinanceiro.exportacao;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.controlefinanceiro.dto.SecaoCsv;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class CsvRelatorioWriterTest {

    private final CsvRelatorioWriter writer = new CsvRelatorioWriter();

    private static List<String> linhas(byte[] csv) {
        assertThat(Arrays.copyOf(csv, 3)).containsExactly(0xEF, 0xBB, 0xBF);
        String texto = new String(csv, 3, csv.length - 3, StandardCharsets.UTF_8);
        assertThat(texto).endsWith("\r\n");
        return List.of(texto.split("\r\n"));
    }

    @Test
    void resumoComPeriodoFiltrosEGeracao() {
        List<String> linhas = linhas(writer.escrever(SecaoCsv.RESUMO, DadosDeExemplo.completo()));
        assertThat(linhas).containsExactly(
                "Indicador;Valor",
                "Período;01/11/2026 a 30/11/2026",
                "Filtros;Sem filtros",
                "Gerado em;01/12/2026 10:30",
                "Total de receitas;5800,50",
                "Total de despesas;1550,75",
                "Saldo;4249,75",
                "Quantidade de receitas;2",
                "Quantidade de despesas;3");
    }

    @Test
    void categoriasNumaUnicaTabelaComTipo() {
        List<String> linhas = linhas(writer.escrever(SecaoCsv.CATEGORIAS, DadosDeExemplo.completo()));
        assertThat(linhas).containsExactly(
                "Tipo;Categoria;Valor;Quantidade;Percentual",
                "Despesa;Moradia;1200,00;1;77,4",
                "Despesa;Alimentação;350,75;2;22,6",
                "Receita;Salário;5000,00;1;86,2",
                "Receita;Freelance;800,50;1;13,8");
    }

    @Test
    void movimentacoesComCamposProtegidos() {
        List<String> linhas = linhas(writer.escrever(SecaoCsv.MOVIMENTACOES, DadosDeExemplo.completo()));
        assertThat(linhas.getFirst()).isEqualTo("Data;Descrição;Categoria;Tipo;Valor");
        assertThat(linhas).contains("18/11/2026;\"Padaria; \"\"café\"\"\";Alimentação;Despesa;150,00",
                "20/11/2026;Freela;Freelance;Receita;800,50");
        assertThat(String.join("\n", linhas)).doesNotContain("DESPESA", "RECEITA");
    }

    @Test
    void protegeAspasQuebrasEEspacos() {
        assertThat(CsvRelatorioWriter.campo("a,b")).isEqualTo("a,b");
        assertThat(CsvRelatorioWriter.campo("linha\nnova")).isEqualTo("\"linha\nnova\"");
        assertThat(CsvRelatorioWriter.campo(" espaço")).isEqualTo("\" espaço\"");
    }

    @Test
    void periodoVazio() {
        DadosRelatorio vazio = new DadosRelatorio(DadosDeExemplo.resumoVazio(), DadosDeExemplo.categoriasVazias(), null,
                List.of(), "Sem filtros", DadosDeExemplo.GERADO_EM);
        assertThat(linhas(writer.escrever(SecaoCsv.RESUMO, vazio)))
                .contains("Total de receitas;0,00", "Saldo;0,00", "Quantidade de despesas;0");
        assertThat(linhas(writer.escrever(SecaoCsv.CATEGORIAS, vazio))).hasSize(1);
        assertThat(linhas(writer.escrever(SecaoCsv.MOVIMENTACOES, vazio))).hasSize(1);
    }
}
