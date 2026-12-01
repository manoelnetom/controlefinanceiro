package br.com.controlefinanceiro.service;

import br.com.controlefinanceiro.dto.CategoriaRelatorio;
import br.com.controlefinanceiro.dto.CategoriasRelatorioResponse;
import br.com.controlefinanceiro.dto.FiltroRelatorio;
import br.com.controlefinanceiro.dto.MovimentacaoResponse;
import br.com.controlefinanceiro.dto.PaginaMovimentacoes;
import br.com.controlefinanceiro.dto.ResumoRelatorioResponse;
import br.com.controlefinanceiro.dto.TotalCategoriaTipo;
import br.com.controlefinanceiro.dto.TotalPorTipo;
import br.com.controlefinanceiro.exception.CategoriaReferenciadaInexistenteException;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.repository.CategoriaRepository;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import br.com.controlefinanceiro.repository.RelatorioRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Relatórios financeiros (004): resumo, categorias e detalhamento, todos com os mesmos filtros.
 * Cálculos no backend, agregados no banco; nada é armazenado (sempre dados atuais — FR-020).
 */
@Service
@Transactional(readOnly = true)
public class RelatorioService {

    static final int TAMANHO_PAGINA = 50;
    private static final Sort ORDEM_CRONOLOGICA_DECRESCENTE = Sort.by(Sort.Order.desc("data"), Sort.Order.desc("id"));

    private final RelatorioRepository relatorioRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final CategoriaRepository categoriaRepository;

    public RelatorioService(RelatorioRepository relatorioRepository, MovimentacaoRepository movimentacaoRepository,
                            CategoriaRepository categoriaRepository) {
        this.relatorioRepository = relatorioRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    /** Período válido (RN02) e categoria existente — mesmas regras da listagem da 002. */
    public void validar(FiltroRelatorio filtro) {
        MovimentacaoService.validarPeriodo(filtro.dataInicio(), filtro.dataFim());
        if (filtro.categoriaId() != null && !categoriaRepository.existsById(filtro.categoriaId())) {
            throw new CategoriaReferenciadaInexistenteException(filtro.categoriaId());
        }
    }

    /** RF02: totais, saldo (receitas − despesas, RN04) e quantidades. */
    public ResumoRelatorioResponse resumo(FiltroRelatorio filtro) {
        validar(filtro);
        List<TotalPorTipo> totais = relatorioRepository.totaisPorTipo(filtro.especificacao());
        TotalPorTipo receitas = doTipo(totais, TipoMovimentacao.RECEITA);
        TotalPorTipo despesas = doTipo(totais, TipoMovimentacao.DESPESA);
        return new ResumoRelatorioResponse(filtro.dataInicio(), filtro.dataFim(), filtro.tipo(), filtro.categoriaId(),
                receitas.total(), despesas.total(), receitas.total().subtract(despesas.total()),
                receitas.quantidade(), despesas.quantidade());
    }

    /** RF03/RF04: todas as categorias por tipo, com percentuais sobre o total do tipo (RN05). */
    public CategoriasRelatorioResponse categorias(FiltroRelatorio filtro) {
        validar(filtro);
        List<TotalCategoriaTipo> linhas = relatorioRepository.totaisPorCategoria(filtro.especificacao());
        List<CategoriaRelatorio> receitas = participacoes(linhas, TipoMovimentacao.RECEITA);
        List<CategoriaRelatorio> despesas = participacoes(linhas, TipoMovimentacao.DESPESA);
        return new CategoriasRelatorioResponse(soma(receitas), soma(despesas), receitas, despesas);
    }

    /** RF06: detalhamento paginado (50), em ordem cronológica decrescente. */
    public PaginaMovimentacoes movimentacoes(FiltroRelatorio filtro, int pagina) {
        validar(filtro);
        Page<MovimentacaoResponse> resultado = movimentacaoRepository
                .findAll(filtro.especificacao(), PageRequest.of(pagina, TAMANHO_PAGINA, ORDEM_CRONOLOGICA_DECRESCENTE))
                .map(MovimentacaoResponse::de);
        return new PaginaMovimentacoes(resultado.getContent(), pagina, TAMANHO_PAGINA, resultado.getTotalElements(),
                resultado.getTotalPages());
    }

    /** Todas as movimentações do relatório, na mesma ordem do detalhamento (exportações). */
    public List<MovimentacaoResponse> todasMovimentacoes(FiltroRelatorio filtro) {
        validar(filtro);
        return movimentacaoRepository.findAll(filtro.especificacao(), ORDEM_CRONOLOGICA_DECRESCENTE).stream()
                .map(MovimentacaoResponse::de)
                .toList();
    }

    /** Nome atual da categoria filtrada (descrição dos filtros nas exportações). */
    public Optional<String> nomeDaCategoria(Long categoriaId) {
        return categoriaId == null ? Optional.empty() : categoriaRepository.findById(categoriaId).map(Categoria::getNome);
    }

    private static TotalPorTipo doTipo(List<TotalPorTipo> totais, TipoMovimentacao tipo) {
        return totais.stream()
                .filter(total -> total.tipo() == tipo)
                .findFirst()
                .orElse(new TotalPorTipo(tipo, BigDecimal.ZERO.setScale(2), 0L));
    }

    private static List<CategoriaRelatorio> participacoes(List<TotalCategoriaTipo> linhas, TipoMovimentacao tipo) {
        List<TotalCategoriaTipo> doTipo = linhas.stream().filter(linha -> linha.tipo() == tipo).toList();
        List<BigDecimal> percentuais = DistribuicaoPercentual.emPercentuais(
                doTipo.stream().map(TotalCategoriaTipo::total).toList());
        return IntStream.range(0, doTipo.size())
                .mapToObj(i -> {
                    TotalCategoriaTipo linha = doTipo.get(i);
                    return new CategoriaRelatorio(linha.categoriaId(), linha.nome(), linha.total(), linha.quantidade(),
                            percentuais.get(i));
                })
                .toList();
    }

    private static BigDecimal soma(List<CategoriaRelatorio> categorias) {
        return categorias.stream().map(CategoriaRelatorio::valor).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
