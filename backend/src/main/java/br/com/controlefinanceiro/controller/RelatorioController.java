package br.com.controlefinanceiro.controller;

import br.com.controlefinanceiro.dto.CategoriasRelatorioResponse;
import br.com.controlefinanceiro.dto.ComparacaoPeriodosResponse;
import br.com.controlefinanceiro.dto.FiltroRelatorio;
import br.com.controlefinanceiro.dto.PaginaMovimentacoes;
import br.com.controlefinanceiro.dto.ResumoRelatorioResponse;
import br.com.controlefinanceiro.dto.SecaoCsv;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.service.ComparacaoService;
import br.com.controlefinanceiro.service.ExportacaoService;
import br.com.controlefinanceiro.service.ExportacaoService.Arquivo;
import br.com.controlefinanceiro.service.RelatorioService;
import jakarta.validation.constraints.Min;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API de relatórios (contracts/relatorios-api.yaml da 004). Os filtros são parâmetros individuais,
 * como na listagem da 002, para que erros de formato mantenham os códigos existentes (research R1).
 */
@RestController
@RequestMapping("/api/relatorios")
public class RelatorioController {

    private static final MediaType TEXT_CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final RelatorioService relatorioService;
    private final ComparacaoService comparacaoService;
    private final ExportacaoService exportacaoService;

    public RelatorioController(RelatorioService relatorioService, ComparacaoService comparacaoService,
                               ExportacaoService exportacaoService) {
        this.relatorioService = relatorioService;
        this.comparacaoService = comparacaoService;
        this.exportacaoService = exportacaoService;
    }

    @GetMapping("/resumo")
    public ResumoRelatorioResponse resumo(@RequestParam LocalDate dataInicio, @RequestParam LocalDate dataFim,
                                          @RequestParam(required = false) TipoMovimentacao tipo,
                                          @RequestParam(required = false) Long categoriaId) {
        return relatorioService.resumo(new FiltroRelatorio(dataInicio, dataFim, tipo, categoriaId));
    }

    @GetMapping("/categorias")
    public CategoriasRelatorioResponse categorias(@RequestParam LocalDate dataInicio, @RequestParam LocalDate dataFim,
                                                  @RequestParam(required = false) TipoMovimentacao tipo,
                                                  @RequestParam(required = false) Long categoriaId) {
        return relatorioService.categorias(new FiltroRelatorio(dataInicio, dataFim, tipo, categoriaId));
    }

    @GetMapping("/comparacao")
    public ComparacaoPeriodosResponse comparacao(@RequestParam LocalDate dataInicio, @RequestParam LocalDate dataFim,
                                                 @RequestParam(required = false) TipoMovimentacao tipo,
                                                 @RequestParam(required = false) Long categoriaId,
                                                 @RequestParam(required = false) LocalDate referenciaInicio,
                                                 @RequestParam(required = false) LocalDate referenciaFim) {
        return comparacaoService.comparar(new FiltroRelatorio(dataInicio, dataFim, tipo, categoriaId),
                referenciaInicio, referenciaFim);
    }

    @GetMapping("/movimentacoes")
    public PaginaMovimentacoes movimentacoes(@RequestParam LocalDate dataInicio, @RequestParam LocalDate dataFim,
                                             @RequestParam(required = false) TipoMovimentacao tipo,
                                             @RequestParam(required = false) Long categoriaId,
                                             @RequestParam(defaultValue = "0")
                                             @Min(value = 0, message = "A página deve ser maior ou igual a zero.")
                                             int pagina) {
        return relatorioService.movimentacoes(new FiltroRelatorio(dataInicio, dataFim, tipo, categoriaId), pagina);
    }

    @GetMapping("/exportacao.csv")
    public ResponseEntity<byte[]> exportarCsv(@RequestParam LocalDate dataInicio, @RequestParam LocalDate dataFim,
                                              @RequestParam(required = false) TipoMovimentacao tipo,
                                              @RequestParam(required = false) Long categoriaId,
                                              @RequestParam String secao) {
        Arquivo arquivo = exportacaoService.csv(new FiltroRelatorio(dataInicio, dataFim, tipo, categoriaId),
                SecaoCsv.fromParametro(secao));
        return download(arquivo, TEXT_CSV);
    }

    @GetMapping("/exportacao.pdf")
    public ResponseEntity<byte[]> exportarPdf(@RequestParam LocalDate dataInicio, @RequestParam LocalDate dataFim,
                                              @RequestParam(required = false) TipoMovimentacao tipo,
                                              @RequestParam(required = false) Long categoriaId,
                                              @RequestParam(required = false) LocalDate referenciaInicio,
                                              @RequestParam(required = false) LocalDate referenciaFim) {
        Arquivo arquivo = exportacaoService.pdf(new FiltroRelatorio(dataInicio, dataFim, tipo, categoriaId),
                referenciaInicio, referenciaFim);
        return download(arquivo, MediaType.APPLICATION_PDF);
    }

    private static ResponseEntity<byte[]> download(Arquivo arquivo, MediaType tipo) {
        return ResponseEntity.ok()
                .contentType(tipo)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(arquivo.nome()).build().toString())
                .body(arquivo.conteudo());
    }
}
