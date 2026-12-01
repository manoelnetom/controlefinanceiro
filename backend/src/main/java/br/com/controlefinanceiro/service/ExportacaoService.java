package br.com.controlefinanceiro.service;

import br.com.controlefinanceiro.dto.CategoriasRelatorioResponse;
import br.com.controlefinanceiro.dto.ComparacaoPeriodosResponse;
import br.com.controlefinanceiro.dto.FiltroRelatorio;
import br.com.controlefinanceiro.dto.MovimentacaoResponse;
import br.com.controlefinanceiro.dto.ResumoRelatorioResponse;
import br.com.controlefinanceiro.dto.SecaoCsv;
import br.com.controlefinanceiro.exportacao.CsvRelatorioWriter;
import br.com.controlefinanceiro.exportacao.DadosRelatorio;
import br.com.controlefinanceiro.exportacao.FormatoBrasileiro;
import br.com.controlefinanceiro.exportacao.PdfRelatorioWriter;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Exportações (RF07, RN10): reúne os dados pelos <strong>mesmos</strong> métodos que alimentam a
 * tela ({@link RelatorioService}, {@link ComparacaoService}) — valores idênticos por construção
 * (critério 10) — e delega a formatação aos escritores CSV/PDF.
 */
@Service
@Transactional(readOnly = true)
public class ExportacaoService {

    public record Arquivo(byte[] conteudo, String nome) {
    }

    private final RelatorioService relatorioService;
    private final ComparacaoService comparacaoService;
    private final CsvRelatorioWriter csvWriter;
    private final PdfRelatorioWriter pdfWriter;
    private final Clock relogio;

    public ExportacaoService(RelatorioService relatorioService, ComparacaoService comparacaoService,
                             CsvRelatorioWriter csvWriter, PdfRelatorioWriter pdfWriter, Clock relogio) {
        this.relatorioService = relatorioService;
        this.comparacaoService = comparacaoService;
        this.csvWriter = csvWriter;
        this.pdfWriter = pdfWriter;
        this.relogio = relogio;
    }

    /** Uma seção por arquivo (Clarification Q2); só a seção escolhida é consultada. */
    public Arquivo csv(FiltroRelatorio filtro, SecaoCsv secao) {
        relatorioService.validar(filtro);
        ResumoRelatorioResponse resumo = secao == SecaoCsv.RESUMO ? relatorioService.resumo(filtro) : null;
        CategoriasRelatorioResponse categorias = secao == SecaoCsv.CATEGORIAS ? relatorioService.categorias(filtro) : null;
        List<MovimentacaoResponse> movimentacoes =
                secao == SecaoCsv.MOVIMENTACOES ? relatorioService.todasMovimentacoes(filtro) : List.of();
        DadosRelatorio dados = new DadosRelatorio(resumo, categorias, null, movimentacoes, descricaoFiltros(filtro),
                LocalDateTime.now(relogio));
        return new Arquivo(csvWriter.escrever(secao, dados),
                "relatorio-" + secao.parametro() + "-" + sufixo(filtro) + ".csv");
    }

    /** Relatório completo; a comparação entra quando o período de referência é informado. */
    public Arquivo pdf(FiltroRelatorio filtro, LocalDate referenciaInicio, LocalDate referenciaFim) {
        ComparacaoPeriodosResponse comparacao = referenciaInicio == null && referenciaFim == null ? null
                : comparacaoService.comparar(filtro, referenciaInicio, referenciaFim);
        DadosRelatorio dados = new DadosRelatorio(relatorioService.resumo(filtro), relatorioService.categorias(filtro),
                comparacao, relatorioService.todasMovimentacoes(filtro), descricaoFiltros(filtro),
                LocalDateTime.now(relogio));
        return new Arquivo(pdfWriter.escrever(dados), "relatorio-" + sufixo(filtro) + ".pdf");
    }

    private String descricaoFiltros(FiltroRelatorio filtro) {
        return FormatoBrasileiro.filtros(filtro.tipo(), relatorioService.nomeDaCategoria(filtro.categoriaId()).orElse(null));
    }

    private static String sufixo(FiltroRelatorio filtro) {
        return filtro.dataInicio() + "_" + filtro.dataFim();
    }
}
