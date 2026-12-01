package br.com.controlefinanceiro.service;

import br.com.controlefinanceiro.dto.FiltroMovimentacoes;
import br.com.controlefinanceiro.dto.MovimentacaoRequest;
import br.com.controlefinanceiro.dto.MovimentacaoResponse;
import br.com.controlefinanceiro.exception.CategoriaIncompativelException;
import br.com.controlefinanceiro.exception.CategoriaReferenciadaInexistenteException;
import br.com.controlefinanceiro.exception.MovimentacaoNaoEncontradaException;
import br.com.controlefinanceiro.exception.PeriodoInvalidoException;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.Movimentacao;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.repository.CategoriaRepository;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import br.com.controlefinanceiro.repository.MovimentacaoSpecifications;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Regras de negócio das movimentações financeiras (Constituição, Princípio III). */
@Service
@Transactional(readOnly = true)
public class MovimentacaoService {

    /** FR-008: data mais recente primeiro; na mesma data, a registrada mais recentemente primeiro. */
    private static final Sort ORDEM_CRONOLOGICA_DECRESCENTE = Sort.by(Sort.Order.desc("data"), Sort.Order.desc("id"));

    private final MovimentacaoRepository movimentacaoRepository;
    private final CategoriaRepository categoriaRepository;

    public MovimentacaoService(MovimentacaoRepository movimentacaoRepository,
                               CategoriaRepository categoriaRepository) {
        this.movimentacaoRepository = movimentacaoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    /** RF01: registra uma movimentação com categoria existente e do mesmo tipo (RN04–RN07). */
    @Transactional
    public MovimentacaoResponse registrar(MovimentacaoRequest requisicao) {
        Categoria categoria = buscarCategoriaReferenciada(requisicao.categoriaId());
        validarCompatibilidade(categoria, requisicao.tipo());
        Movimentacao movimentacao = new Movimentacao(requisicao.descricao(), requisicao.valor(), requisicao.data(),
                requisicao.tipo(), categoria);
        return MovimentacaoResponse.de(movimentacaoRepository.save(movimentacao));
    }

    /**
     * RF04: altera todos os dados com as mesmas validações do registro. Todas as verificações
     * ocorrem antes de modificar a entidade, sem alterações parciais.
     */
    @Transactional
    public MovimentacaoResponse alterar(Long id, MovimentacaoRequest requisicao) {
        Movimentacao movimentacao = buscarEntidade(id);
        Categoria categoria = buscarCategoriaReferenciada(requisicao.categoriaId());
        validarCompatibilidade(categoria, requisicao.tipo());
        movimentacao.alterar(requisicao.descricao(), requisicao.valor(), requisicao.data(), requisicao.tipo(),
                categoria);
        return MovimentacaoResponse.de(movimentacao);
    }

    /** RF05: exclui definitivamente; os resumos passam a desconsiderá-la (FR-016). */
    @Transactional
    public void excluir(Long id) {
        movimentacaoRepository.delete(buscarEntidade(id));
    }

    /** RF02/RF06–RF08: lista com filtros opcionais e combináveis (FR-010, FR-011). */
    public List<MovimentacaoResponse> listar(FiltroMovimentacoes filtro) {
        return listar(filtro, null);
    }

    /**
     * Mesma listagem, limitada às {@code limite} primeiras na ordem cronológica decrescente
     * (últimas movimentações do dashboard — 003). Sem limite, comportamento idêntico ao anterior.
     */
    public List<MovimentacaoResponse> listar(FiltroMovimentacoes filtro, Integer limite) {
        validarPeriodo(filtro.dataInicio(), filtro.dataFim());
        if (filtro.categoriaId() != null && !categoriaRepository.existsById(filtro.categoriaId())) {
            throw new CategoriaReferenciadaInexistenteException(filtro.categoriaId());
        }
        var especificacao = MovimentacaoSpecifications.doTipo(filtro.tipo())
                .and(MovimentacaoSpecifications.daCategoria(filtro.categoriaId()))
                .and(MovimentacaoSpecifications.aPartirDe(filtro.dataInicio()))
                .and(MovimentacaoSpecifications.ate(filtro.dataFim()));
        List<Movimentacao> movimentacoes = limite == null
                ? movimentacaoRepository.findAll(especificacao, ORDEM_CRONOLOGICA_DECRESCENTE)
                : movimentacaoRepository.findAll(especificacao,
                        PageRequest.of(0, limite, ORDEM_CRONOLOGICA_DECRESCENTE)).getContent();
        return movimentacoes.stream().map(MovimentacaoResponse::de).toList();
    }

    /** RF03: consulta uma movimentação pelo identificador. */
    public MovimentacaoResponse buscarPorId(Long id) {
        return MovimentacaoResponse.de(buscarEntidade(id));
    }

    /** A data inicial não pode ser posterior à final (ambas opcionais). */
    static void validarPeriodo(LocalDate dataInicio, LocalDate dataFim) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new PeriodoInvalidoException();
        }
    }

    private Movimentacao buscarEntidade(Long id) {
        return movimentacaoRepository.findComCategoriaById(id)
                .orElseThrow(() -> new MovimentacaoNaoEncontradaException(id));
    }

    /** RN04/RN07: a categoria informada precisa existir. */
    private Categoria buscarCategoriaReferenciada(Long categoriaId) {
        return categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new CategoriaReferenciadaInexistenteException(categoriaId));
    }

    /** RN05/RN06: o tipo da categoria deve ser igual ao tipo da movimentação. */
    private static void validarCompatibilidade(Categoria categoria, TipoMovimentacao tipo) {
        if (!categoria.aceita(tipo)) {
            throw new CategoriaIncompativelException(categoria.getNome(), categoria.getTipo(), tipo);
        }
    }
}
