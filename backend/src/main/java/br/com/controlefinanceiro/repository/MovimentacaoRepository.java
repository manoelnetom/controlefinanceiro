package br.com.controlefinanceiro.repository;

import br.com.controlefinanceiro.dto.TotaisPeriodo;
import br.com.controlefinanceiro.model.Movimentacao;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MovimentacaoRepository
        extends JpaRepository<Movimentacao, Long>, JpaSpecificationExecutor<Movimentacao> {

    boolean existsByCategoriaId(Long categoriaId);

    /** Listagem filtrada, carregando a categoria na mesma consulta (evita N+1 ao exibir o nome). */
    @Override
    @EntityGraph(attributePaths = "categoria")
    List<Movimentacao> findAll(Specification<Movimentacao> especificacao, Sort ordenacao);

    @EntityGraph(attributePaths = "categoria")
    @Query("select m from Movimentacao m where m.id = :id")
    Optional<Movimentacao> findComCategoriaById(@Param("id") Long id);

    /**
     * Totais de receitas e despesas do período, calculados no banco (research R6).
     * COALESCE com literal BigDecimal garante zero (não nulo) em períodos sem movimentações.
     */
    @Query("""
            select new br.com.controlefinanceiro.dto.TotaisPeriodo(
                coalesce(sum(case when m.tipo = br.com.controlefinanceiro.model.TipoMovimentacao.RECEITA
                    then m.valor end), 0.00BD),
                coalesce(sum(case when m.tipo = br.com.controlefinanceiro.model.TipoMovimentacao.DESPESA
                    then m.valor end), 0.00BD))
            from Movimentacao m
            where m.data between :inicio and :fim
            """)
    TotaisPeriodo totaisNoPeriodo(@Param("inicio") LocalDate inicio, @Param("fim") LocalDate fim);
}
