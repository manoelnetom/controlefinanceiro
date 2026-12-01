package br.com.controlefinanceiro.exportacao;

import static br.com.controlefinanceiro.exportacao.FormatoBrasileiro.moeda;

import br.com.controlefinanceiro.dto.CategoriaRelatorio;
import br.com.controlefinanceiro.dto.ComparacaoPeriodosResponse;
import br.com.controlefinanceiro.dto.Diferenca;
import br.com.controlefinanceiro.dto.MovimentacaoResponse;
import br.com.controlefinanceiro.dto.ResumoRelatorioResponse;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfTemplate;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * PDF A4 do relatório completo (FR-018, research R8): cabeçalho, resumo, categorias e comparação
 * (tabela + gráfico de barras desenhado com as primitivas vetoriais do OpenPDF) e detalhamento.
 * Cores da aplicação acompanhadas de rótulos e valores em texto (legível em impressão sem cor).
 */
@Component
public class PdfRelatorioWriter {

    static final String SEM_MOVIMENTACOES = "Nenhuma movimentação no período.";

    private static final Color COR_TEXTO = new Color(0x1f, 0x29, 0x33);
    private static final Color COR_SUAVE = new Color(0x52, 0x60, 0x6d);
    private static final Color COR_BORDA = new Color(0xd9, 0xde, 0xe4);
    private static final Color COR_CABECALHO = new Color(0xf5, 0xf6, 0xf8);
    private static final Color COR_RECEITA = new Color(0x04, 0x78, 0x57);
    private static final Color COR_DESPESA = new Color(0xb9, 0x1c, 0x1c);
    private static final Color COR_ANALISADO = new Color(0x1d, 0x4e, 0xd8);
    private static final Color COR_REFERENCIA = new Color(0xb8, 0xc2, 0xcc);
    private static final float LARGURA_UTIL = PageSize.A4.getWidth() - 72;

    private final BaseFont fonte;
    private final BaseFont fonteNegrito;

    public PdfRelatorioWriter() {
        try {
            fonte = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            fonteNegrito = BaseFont.createFont(BaseFont.HELVETICA_BOLD, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public byte[] escrever(DadosRelatorio dados) {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.A4, 36, 36, 36, 36);
        try {
            PdfWriter escritor = PdfWriter.getInstance(documento, saida);
            documento.addTitle("Relatório financeiro");
            documento.open();
            cabecalho(documento, dados);
            resumo(documento, dados.resumo());
            TipoMovimentacao tipo = dados.resumo().tipo();
            if (tipo != TipoMovimentacao.RECEITA) {
                categorias(documento, escritor, "Despesas por categoria", "Nenhuma despesa no período.",
                        dados.categorias().despesas(), COR_DESPESA);
            }
            if (tipo != TipoMovimentacao.DESPESA) {
                categorias(documento, escritor, "Receitas por categoria", "Nenhuma receita no período.",
                        dados.categorias().receitas(), COR_RECEITA);
            }
            if (dados.comparacao() != null) {
                comparacao(documento, escritor, dados.comparacao());
            }
            detalhamento(documento, dados.movimentacoes());
        } catch (DocumentException e) {
            throw new IllegalStateException("Falha ao gerar o PDF do relatório", e);
        } finally {
            if (documento.isOpen()) {
                documento.close();
            }
        }
        return saida.toByteArray();
    }

    private void cabecalho(Document documento, DadosRelatorio dados) {
        documento.add(new Paragraph("Relatório financeiro", fonte(fonteNegrito, 18, COR_TEXTO)));
        Font informacao = fonte(fonte, 10, COR_SUAVE);
        documento.add(new Paragraph("Período: "
                + FormatoBrasileiro.periodo(dados.resumo().dataInicio(), dados.resumo().dataFim()), informacao));
        documento.add(new Paragraph("Filtros: " + dados.descricaoFiltros(), informacao));
        documento.add(new Paragraph("Gerado em " + FormatoBrasileiro.dataHora(dados.geradoEm()), informacao));
    }

    private void resumo(Document documento, ResumoRelatorioResponse resumo) {
        titulo(documento, "Resumo");
        PdfPTable tabela = tabela(new float[] {3, 2}, "Indicador", "Valor");
        TipoMovimentacao tipo = resumo.tipo();
        if (tipo != TipoMovimentacao.DESPESA) {
            linha(tabela, "Total de receitas", moeda(resumo.totalReceitas()));
        }
        if (tipo != TipoMovimentacao.RECEITA) {
            linha(tabela, "Total de despesas", moeda(resumo.totalDespesas()));
        }
        String saldo = moeda(resumo.saldo()) + (resumo.saldo().signum() < 0 ? " (saldo negativo)" : "");
        linha(tabela, "Saldo", saldo);
        if (tipo != TipoMovimentacao.DESPESA) {
            linha(tabela, "Quantidade de receitas", String.valueOf(resumo.quantidadeReceitas()));
        }
        if (tipo != TipoMovimentacao.RECEITA) {
            linha(tabela, "Quantidade de despesas", String.valueOf(resumo.quantidadeDespesas()));
        }
        documento.add(tabela);
        if (resumo.quantidadeReceitas() + resumo.quantidadeDespesas() == 0) {
            documento.add(new Paragraph(SEM_MOVIMENTACOES, fonte(fonte, 10, COR_SUAVE)));
        }
    }

    private void categorias(Document documento, PdfWriter escritor, String titulo, String vazio,
                            List<CategoriaRelatorio> categorias, Color cor) {
        titulo(documento, titulo);
        if (categorias.isEmpty()) {
            documento.add(new Paragraph(vazio, fonte(fonte, 10, COR_SUAVE)));
            return;
        }
        documento.add(graficoDeBarras(escritor, categorias, cor));
        PdfPTable tabela = tabela(new float[] {4, 3, 1.2f, 1.2f}, "Categoria", "Valor", "Qtd.", "%");
        categorias.forEach(c -> linha(tabela, c.nome(), moeda(c.valor()), String.valueOf(c.quantidade()),
                FormatoBrasileiro.percentual(c.percentual()) + "%"));
        documento.add(tabela);
    }

    /** Barras horizontais proporcionais ao percentual, com nome, valor e percentual em texto. */
    private Image graficoDeBarras(PdfWriter escritor, List<CategoriaRelatorio> categorias, Color cor) {
        float alturaLinha = 16;
        float larguraRotulo = 150;
        float larguraMaximaBarra = 210;
        float altura = categorias.size() * alturaLinha + 4;
        BigDecimal maior = categorias.stream().map(CategoriaRelatorio::percentual)
                .reduce(BigDecimal.ZERO, BigDecimal::max);
        PdfTemplate grafico = escritor.getDirectContent().createTemplate(LARGURA_UTIL, altura);
        for (int i = 0; i < categorias.size(); i++) {
            CategoriaRelatorio categoria = categorias.get(i);
            float y = altura - (i + 1) * alturaLinha;
            float largura = maior.signum() == 0 ? 0
                    : categoria.percentual().divide(maior, MathContext.DECIMAL64).floatValue() * larguraMaximaBarra;
            retangulo(grafico, larguraRotulo, y + 3, Math.max(largura, 1), alturaLinha - 6, cor);
            texto(grafico, fonte, 8, COR_TEXTO, abreviar(categoria.nome(), larguraRotulo - 6, 8), 0, y + 5,
                    PdfContentByte.ALIGN_LEFT);
            texto(grafico, fonte, 8, COR_TEXTO, moeda(categoria.valor()) + " · "
                    + FormatoBrasileiro.percentual(categoria.percentual()) + "%",
                    larguraRotulo + Math.max(largura, 1) + 4, y + 5, PdfContentByte.ALIGN_LEFT);
        }
        return imagem(grafico);
    }

    private void comparacao(Document documento, PdfWriter escritor, ComparacaoPeriodosResponse comparacao) {
        ResumoRelatorioResponse a = comparacao.analisado();
        ResumoRelatorioResponse r = comparacao.referencia();
        titulo(documento, "Comparação entre períodos");
        Font informacao = fonte(fonte, 10, COR_SUAVE);
        documento.add(new Paragraph("Período analisado: " + FormatoBrasileiro.periodo(a.dataInicio(), a.dataFim())
                + " · Referência: " + FormatoBrasileiro.periodo(r.dataInicio(), r.dataFim()), informacao));
        documento.add(graficoDeColunas(escritor, comparacao));
        PdfPTable tabela = tabela(new float[] {2, 2.4f, 2.4f, 2.4f, 2.2f},
                "Indicador", "Analisado", "Referência", "Diferença", "Variação");
        TipoMovimentacao tipo = a.tipo();
        if (tipo != TipoMovimentacao.DESPESA) {
            linhaComparacao(tabela, "Receitas", a.totalReceitas(), r.totalReceitas(), comparacao.receitas());
        }
        if (tipo != TipoMovimentacao.RECEITA) {
            linhaComparacao(tabela, "Despesas", a.totalDespesas(), r.totalDespesas(), comparacao.despesas());
        }
        linhaComparacao(tabela, "Saldo", a.saldo(), r.saldo(), comparacao.saldo());
        documento.add(tabela);
    }

    private void linhaComparacao(PdfPTable tabela, String indicador, BigDecimal analisado, BigDecimal referencia,
                                 Diferenca diferenca) {
        String sinal = diferenca.absoluta().signum() > 0 ? "+" : "";
        String variacao = diferenca.percentual() == null ? "sem base de comparação"
                : (diferenca.percentual().signum() > 0 ? "+" : "") + FormatoBrasileiro.percentual(diferenca.percentual())
                + "%";
        linha(tabela, indicador, moeda(analisado), moeda(referencia), sinal + moeda(diferenca.absoluta()), variacao);
    }

    /** Colunas agrupadas (analisado × referência) para receitas, despesas e saldo, com linha do zero. */
    private Image graficoDeColunas(PdfWriter escritor, ComparacaoPeriodosResponse comparacao) {
        ResumoRelatorioResponse a = comparacao.analisado();
        ResumoRelatorioResponse r = comparacao.referencia();
        String[] grupos = {"Receitas", "Despesas", "Saldo"};
        BigDecimal[][] valores = {
                {a.totalReceitas(), r.totalReceitas()},
                {a.totalDespesas(), r.totalDespesas()},
                {a.saldo(), r.saldo()}};
        float altura = 190;
        float topo = altura - 30;
        float base = 34;
        BigDecimal maiorPositivo = BigDecimal.ZERO;
        BigDecimal maiorNegativo = BigDecimal.ZERO;
        for (BigDecimal[] par : valores) {
            for (BigDecimal valor : par) {
                maiorPositivo = maiorPositivo.max(valor);
                maiorNegativo = maiorNegativo.max(valor.negate());
            }
        }
        BigDecimal amplitude = maiorPositivo.add(maiorNegativo);
        float alturaUtil = topo - base;
        float escalaNegativa = amplitude.signum() == 0 ? 0
                : maiorNegativo.divide(amplitude, MathContext.DECIMAL64).floatValue();
        float zero = base + alturaUtil * escalaNegativa;

        PdfTemplate grafico = escritor.getDirectContent().createTemplate(LARGURA_UTIL, altura);
        retangulo(grafico, 0, altura - 12, 10, 10, COR_ANALISADO);
        texto(grafico, fonte, 8, COR_TEXTO, "Período analisado", 14, altura - 10, PdfContentByte.ALIGN_LEFT);
        retangulo(grafico, 110, altura - 12, 10, 10, COR_REFERENCIA);
        texto(grafico, fonte, 8, COR_TEXTO, "Referência", 124, altura - 10, PdfContentByte.ALIGN_LEFT);

        float larguraGrupo = LARGURA_UTIL / grupos.length;
        float larguraColuna = 44;
        for (int g = 0; g < grupos.length; g++) {
            float centro = larguraGrupo * g + larguraGrupo / 2;
            for (int c = 0; c < 2; c++) {
                BigDecimal valor = valores[g][c];
                float x = c == 0 ? centro - larguraColuna - 3 : centro + 3;
                float alturaColuna = amplitude.signum() == 0 ? 0
                        : valor.abs().divide(amplitude, MathContext.DECIMAL64).floatValue() * alturaUtil;
                float y = valor.signum() < 0 ? zero - alturaColuna : zero;
                retangulo(grafico, x, y, larguraColuna, Math.max(alturaColuna, 0.5f),
                        c == 0 ? COR_ANALISADO : COR_REFERENCIA);
                float yRotulo = valor.signum() < 0 ? y - 9 : y + alturaColuna + 2;
                texto(grafico, fonte, 7, COR_TEXTO, moeda(valor), x + larguraColuna / 2, yRotulo,
                        PdfContentByte.ALIGN_CENTER);
            }
            texto(grafico, fonteNegrito, 9, COR_TEXTO, grupos[g], centro, 4, PdfContentByte.ALIGN_CENTER);
        }
        grafico.setColorStroke(COR_SUAVE);
        grafico.setLineWidth(0.6f);
        grafico.moveTo(0, zero);
        grafico.lineTo(LARGURA_UTIL, zero);
        grafico.stroke();
        return imagem(grafico);
    }

    private void detalhamento(Document documento, List<MovimentacaoResponse> movimentacoes) {
        titulo(documento, "Movimentações");
        if (movimentacoes.isEmpty()) {
            documento.add(new Paragraph(SEM_MOVIMENTACOES, fonte(fonte, 10, COR_SUAVE)));
            return;
        }
        PdfPTable tabela = tabela(new float[] {1.6f, 4, 2.6f, 1.4f, 2.4f}, "Data", "Descrição", "Categoria", "Tipo",
                "Valor");
        movimentacoes.forEach(m -> linha(tabela, FormatoBrasileiro.data(m.data()), m.descricao(), m.categoriaNome(),
                FormatoBrasileiro.tipo(m.tipo()),
                (m.tipo() == TipoMovimentacao.RECEITA ? "+ " : "- ") + moeda(m.valor())));
        documento.add(tabela);
    }

    private void titulo(Document documento, String texto) {
        Paragraph titulo = new Paragraph(texto, fonte(fonteNegrito, 13, COR_TEXTO));
        titulo.setSpacingBefore(14);
        titulo.setSpacingAfter(6);
        documento.add(titulo);
    }

    private PdfPTable tabela(float[] larguras, String... cabecalho) {
        PdfPTable tabela = new PdfPTable(larguras);
        tabela.setWidthPercentage(100);
        tabela.setHeaderRows(1);
        tabela.setSpacingBefore(4);
        Font negrito = fonte(fonteNegrito, 9, COR_TEXTO);
        for (int i = 0; i < cabecalho.length; i++) {
            PdfPCell celula = celula(cabecalho[i], negrito, i > 0 && i == cabecalho.length - 1);
            celula.setBackgroundColor(COR_CABECALHO);
            tabela.addCell(celula);
        }
        return tabela;
    }

    private void linha(PdfPTable tabela, String... valores) {
        Font normal = fonte(fonte, 9, COR_TEXTO);
        for (int i = 0; i < valores.length; i++) {
            tabela.addCell(celula(valores[i], normal, i > 0 && i == valores.length - 1));
        }
    }

    private static PdfPCell celula(String texto, Font fonte, boolean direita) {
        PdfPCell celula = new PdfPCell(new Phrase(texto == null ? "" : texto, fonte));
        celula.setBorderColor(COR_BORDA);
        celula.setPadding(4);
        celula.setHorizontalAlignment(direita ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
        return celula;
    }

    private static Font fonte(BaseFont base, float tamanho, Color cor) {
        return new Font(base, tamanho, Font.NORMAL, cor);
    }

    private String abreviar(String texto, float largura, float tamanho) {
        if (fonte.getWidthPoint(texto, tamanho) <= largura) {
            return texto;
        }
        String resultado = texto;
        while (!resultado.isEmpty() && fonte.getWidthPoint(resultado + "...", tamanho) > largura) {
            resultado = resultado.substring(0, resultado.length() - 1);
        }
        return resultado + "...";
    }

    private static void retangulo(PdfTemplate grafico, float x, float y, float largura, float altura, Color cor) {
        grafico.setColorFill(cor);
        grafico.rectangle(x, y, largura, altura);
        grafico.fill();
    }

    private static void texto(PdfTemplate grafico, BaseFont base, float tamanho, Color cor, String texto, float x,
                              float y, int alinhamento) {
        grafico.beginText();
        grafico.setFontAndSize(base, tamanho);
        grafico.setColorFill(cor);
        grafico.showTextAligned(alinhamento, texto, x, y, 0);
        grafico.endText();
    }

    private static Image imagem(PdfTemplate grafico) {
        try {
            Image imagem = Image.getInstance(grafico);
            imagem.setSpacingBefore(4);
            return imagem;
        } catch (DocumentException e) {
            throw new IllegalStateException("Falha ao desenhar o gráfico do relatório", e);
        }
    }
}
