package br.com.controlefinanceiro.repository;

import br.com.controlefinanceiro.dto.TotalCategoriaTipo;
import br.com.controlefinanceiro.dto.TotalPorTipo;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.Movimentacao;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

/**
 * Agregações no banco com Criteria API, reaproveitando os predicados de
 * {@link MovimentacaoSpecifications} (filtros opcionais sem problemas de tipagem de parâmetros nulos).
 */
@Repository
public class RelatorioRepositoryImpl implements RelatorioRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public List<TotalPorTipo> totaisPorTipo(Specification<Movimentacao> filtro) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<TotalPorTipo> consulta = cb.createQuery(TotalPorTipo.class);
        Root<Movimentacao> movimentacao = consulta.from(Movimentacao.class);
        consulta.select(cb.construct(TotalPorTipo.class, movimentacao.get("tipo"),
                cb.sum(movimentacao.<BigDecimal>get("valor")), cb.count(movimentacao)));
        aplicar(filtro, movimentacao, consulta, cb);
        consulta.groupBy(movimentacao.get("tipo"));
        return entityManager.createQuery(consulta).getResultList();
    }

    @Override
    public List<TotalCategoriaTipo> totaisPorCategoria(Specification<Movimentacao> filtro) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<TotalCategoriaTipo> consulta = cb.createQuery(TotalCategoriaTipo.class);
        Root<Movimentacao> movimentacao = consulta.from(Movimentacao.class);
        Join<Movimentacao, Categoria> categoria = movimentacao.join("categoria");
        Expression<BigDecimal> soma = cb.sum(movimentacao.<BigDecimal>get("valor"));
        consulta.select(cb.construct(TotalCategoriaTipo.class, categoria.get("id"), categoria.get("nome"),
                movimentacao.get("tipo"), soma, cb.count(movimentacao)));
        aplicar(filtro, movimentacao, consulta, cb);
        consulta.groupBy(categoria.get("id"), categoria.get("nome"), movimentacao.get("tipo"));
        consulta.orderBy(cb.desc(soma), cb.asc(categoria.get("nome")), cb.asc(categoria.get("id")));
        return entityManager.createQuery(consulta).getResultList();
    }

    private static void aplicar(Specification<Movimentacao> filtro, Root<Movimentacao> raiz,
                                CriteriaQuery<?> consulta, CriteriaBuilder cb) {
        Predicate predicado = filtro.toPredicate(raiz, consulta, cb);
        if (predicado != null) {
            consulta.where(predicado);
        }
    }
}
