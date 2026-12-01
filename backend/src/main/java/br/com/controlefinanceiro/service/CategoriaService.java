package br.com.controlefinanceiro.service;

import br.com.controlefinanceiro.dto.CategoriaAlteracaoRequest;
import br.com.controlefinanceiro.dto.CategoriaCriacaoRequest;
import br.com.controlefinanceiro.dto.CategoriaResponse;
import br.com.controlefinanceiro.exception.CategoriaDuplicadaException;
import br.com.controlefinanceiro.exception.CategoriaEmUsoException;
import br.com.controlefinanceiro.exception.CategoriaNaoEncontradaException;
import br.com.controlefinanceiro.exception.TipoImutavelException;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.repository.CategoriaRepository;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import br.com.controlefinanceiro.util.NomeNormalizador;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Concentra as regras de negócio de categorias (Constituição, Princípio III). */
@Service
@Transactional(readOnly = true)
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final MovimentacaoRepository movimentacaoRepository;

    public CategoriaService(CategoriaRepository categoriaRepository,
                            MovimentacaoRepository movimentacaoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.movimentacaoRepository = movimentacaoRepository;
    }

    /** RF01: cadastra uma categoria, recusando nome duplicado no mesmo tipo (RN03). */
    @Transactional
    public CategoriaResponse criar(CategoriaCriacaoRequest requisicao) {
        Categoria categoria = new Categoria(requisicao.nome(), requisicao.tipo(), requisicao.descricao());
        if (categoriaRepository.existsByNomeNormalizadoAndTipo(categoria.getNomeNormalizado(), categoria.getTipo())) {
            throw new CategoriaDuplicadaException(categoria.getNome(), categoria.getTipo());
        }
        return CategoriaResponse.de(categoriaRepository.save(categoria));
    }

    /** RF02/RF06: lista todas as categorias ou apenas as do tipo informado, em ordem alfabética. */
    public List<CategoriaResponse> listar(TipoMovimentacao tipo) {
        List<Categoria> categorias = (tipo == null)
                ? categoriaRepository.findAllByOrderByNomeNormalizadoAscNomeAscIdAsc()
                : categoriaRepository.findByTipoOrderByNomeNormalizadoAscNomeAscIdAsc(tipo);
        return categorias.stream().map(CategoriaResponse::de).toList();
    }

    /** RF03: consulta uma categoria pelo identificador. */
    public CategoriaResponse buscarPorId(Long id) {
        return CategoriaResponse.de(buscarEntidade(id));
    }

    /**
     * RF04: altera nome e descrição. O tipo é imutável (FR-012) e o novo nome não pode
     * coincidir com o de outra categoria do mesmo tipo (RN03). Todas as verificações ocorrem
     * antes de modificar a entidade, para não deixar alterações parciais (FR-019).
     */
    @Transactional
    public CategoriaResponse alterar(Long id, CategoriaAlteracaoRequest requisicao) {
        Categoria categoria = buscarEntidade(id);
        if (requisicao.tipo() != null && requisicao.tipo() != categoria.getTipo()) {
            throw new TipoImutavelException();
        }
        String nomeNormalizado = NomeNormalizador.normalizar(requisicao.nome());
        if (categoriaRepository.existsByNomeNormalizadoAndTipoAndIdNot(nomeNormalizado, categoria.getTipo(), id)) {
            throw new CategoriaDuplicadaException(requisicao.nome(), categoria.getTipo());
        }
        categoria.alterar(requisicao.nome(), requisicao.descricao());
        return CategoriaResponse.de(categoria);
    }

    /**
     * RF05: exclui definitivamente uma categoria sem movimentações associadas (RN07).
     * A chave estrangeira do banco é a segunda barreira contra exclusões concorrentes.
     */
    @Transactional
    public void excluir(Long id) {
        Categoria categoria = buscarEntidade(id);
        if (movimentacaoRepository.existsByCategoriaId(id)) {
            throw new CategoriaEmUsoException(categoria.getNome());
        }
        categoriaRepository.delete(categoria);
    }

    private Categoria buscarEntidade(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new CategoriaNaoEncontradaException(id));
    }
}
