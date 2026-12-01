package br.com.controlefinanceiro.controller;

import br.com.controlefinanceiro.dto.FiltroMovimentacoes;
import br.com.controlefinanceiro.dto.MovimentacaoRequest;
import br.com.controlefinanceiro.dto.MovimentacaoResponse;
import br.com.controlefinanceiro.dto.ResumoFinanceiroResponse;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.service.MovimentacaoService;
import br.com.controlefinanceiro.service.ResumoFinanceiroService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Camada HTTP de movimentações: recebe, valida o formato e delega aos serviços. */
@RestController
@RequestMapping("/api/movimentacoes")
public class MovimentacaoController {

    private static final String MENSAGEM_LIMITE = "O limite deve estar entre 1 e 50.";

    private final MovimentacaoService movimentacaoService;
    private final ResumoFinanceiroService resumoFinanceiroService;

    public MovimentacaoController(MovimentacaoService movimentacaoService,
                                  ResumoFinanceiroService resumoFinanceiroService) {
        this.movimentacaoService = movimentacaoService;
        this.resumoFinanceiroService = resumoFinanceiroService;
    }

    @GetMapping
    public List<MovimentacaoResponse> listar(@RequestParam(required = false) TipoMovimentacao tipo,
                                             @RequestParam(required = false) Long categoriaId,
                                             @RequestParam(required = false) LocalDate dataInicio,
                                             @RequestParam(required = false) LocalDate dataFim,
                                             @RequestParam(required = false)
                                             @Min(value = 1, message = MENSAGEM_LIMITE)
                                             @Max(value = 50, message = MENSAGEM_LIMITE) Integer limite) {
        return movimentacaoService.listar(new FiltroMovimentacoes(tipo, categoriaId, dataInicio, dataFim), limite);
    }

    /** Resumo do período; ignora filtros de tipo/categoria (Clarification Q1). */
    @GetMapping("/resumo")
    public ResumoFinanceiroResponse resumir(@RequestParam(required = false) LocalDate dataInicio,
                                            @RequestParam(required = false) LocalDate dataFim) {
        return resumoFinanceiroService.resumir(dataInicio, dataFim);
    }

    @GetMapping("/{id}")
    public MovimentacaoResponse buscarPorId(@PathVariable Long id) {
        return movimentacaoService.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<MovimentacaoResponse> registrar(@Valid @RequestBody MovimentacaoRequest requisicao) {
        MovimentacaoResponse criada = movimentacaoService.registrar(requisicao);
        URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criada.id()).toUri();
        return ResponseEntity.created(localizacao).body(criada);
    }

    @PutMapping("/{id}")
    public MovimentacaoResponse alterar(@PathVariable Long id, @Valid @RequestBody MovimentacaoRequest requisicao) {
        return movimentacaoService.alterar(id, requisicao);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        movimentacaoService.excluir(id);
    }
}
