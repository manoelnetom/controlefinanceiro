package br.com.controlefinanceiro.repository;

import br.com.controlefinanceiro.dto.TotaisPeriodo;
import br.com.controlefinanceiro.dto.TotalMensalPorTipo;
import br.com.controlefinanceiro.dto.TotalPorCategoria;
import br.com.controlefinanceiro.model.Movimentacao;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    /** Listagem limitada (ex.: últimas movimentações do dashboard), também com a categoria carregada. */
    @Override
    @EntityGraph(attributePaths = "categoria")
    Page<Movimentacao> findAll(Specification<Movimentacao> especificacao, Pageable paginacao);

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

    /** Totais por mês e tipo numa única consulta (evolução do dashboard — research R3 da 003). */
    @Query("""
            select new br.com.controlefinanceiro.dto.TotalMensalPorTipo(
                year(m.data), month(m.data), m.tipo, sum(m.valor))
            from Movimentacao m
            where m.data between :inicio and :fim
            group by year(m.data), month(m.data), m.tipo
            """)
    List<TotalMensalPorTipo> totaisMensaisPorTipo(@Param("inicio") LocalDate inicio, @Param("fim") LocalDate fim);

    /** Despesas agrupadas por categoria, da maior para a menor (dashboard — research R5 da 003). */
    @Query("""
            select new br.com.controlefinanceiro.dto.TotalPorCategoria(c.id, c.nome, sum(m.valor))
            from Movimentacao m join m.categoria c
            where m.tipo = br.com.controlefinanceiro.model.TipoMovimentacao.DESPESA
              and m.data between :inicio and :fim
            group by c.id, c.nome
            order by sum(m.valor) desc, c.nome asc
            """)
    List<TotalPorCategoria> despesasPorCategoria(@Param("inicio") LocalDate inicio, @Param("fim") LocalDate fim);
}
