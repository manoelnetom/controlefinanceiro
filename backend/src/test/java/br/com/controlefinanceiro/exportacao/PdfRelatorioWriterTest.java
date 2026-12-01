package br.com.controlefinanceiro.exportacao;

import static org.assertj.core.api.Assertions.assertThat;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class PdfRelatorioWriterTest {

    private final PdfRelatorioWriter writer = new PdfRelatorioWriter();

    /** Texto de todas as páginas (o mesmo recurso usado nos testes de integração). */
    static String texto(byte[] pdf) throws IOException {
        PdfReader leitor = new PdfReader(pdf);
        PdfTextExtractor extrator = new PdfTextExtractor(leitor);
        StringBuilder texto = new StringBuilder();
        for (int pagina = 1; pagina <= leitor.getNumberOfPages(); pagina++) {
            texto.append(extrator.getTextFromPage(pagina)).append('\n');
        }
        leitor.close();
        return texto.toString();
    }

    @Test
    void relatorioCompletoComTabelasGraficosEComparacao() throws IOException {
        byte[] pdf = writer.escrever(DadosDeExemplo.completo());

        assertThat(new String(Arrays.copyOf(pdf, 4), StandardCharsets.US_ASCII)).isEqualTo("%PDF");
        assertThat(texto(pdf)).contains("Relatório financeiro", "01/11/2026 a 30/11/2026", "Sem filtros",
                "Gerado em 01/12/2026 10:30", "R$ 5.800,50", "R$ 1.550,75", "R$ 4.249,75", "Moradia", "77,4%",
                "Alimentação", "Comparação entre períodos", "+R$ 490,35", "+13,0%", "Padaria; \"café\"");
    }

    @Test
    void detalhamentoContinuaNasPaginasSeguintes() throws IOException {
        DadosRelatorio dados = new DadosRelatorio(DadosDeExemplo.resumo(), DadosDeExemplo.categorias(), null,
                DadosDeExemplo.muitasMovimentacoes(120), "Sem filtros", DadosDeExemplo.GERADO_EM);
        byte[] pdf = writer.escrever(dados);

        PdfReader leitor = new PdfReader(pdf);
        assertThat(leitor.getNumberOfPages()).isGreaterThan(1);
        String ultimaPagina = new PdfTextExtractor(leitor).getTextFromPage(leitor.getNumberOfPages());
        assertThat(ultimaPagina).contains("Lançamento 119", "Descrição");
        assertThat(texto(pdf)).doesNotContain("Comparação entre períodos");
    }

    @Test
    void periodoVazio() throws IOException {
        DadosRelatorio vazio = new DadosRelatorio(DadosDeExemplo.resumoVazio(), DadosDeExemplo.categoriasVazias(), null,
                List.of(), "Sem filtros", DadosDeExemplo.GERADO_EM);
        assertThat(texto(writer.escrever(vazio))).contains("Nenhuma movimentação no período.", "R$ 0,00",
                "Nenhuma despesa no período.", "Nenhuma receita no período.");
    }
}
