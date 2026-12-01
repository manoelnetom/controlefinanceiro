package br.com.controlefinanceiro.repository;

import br.com.controlefinanceiro.model.Movimentacao;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.time.LocalDate;
import org.springframework.data.jpa.domain.Specification;

/**
 * Predicados opcionais da listagem de movimentações (research R5). Cada método devolve
 * "sem restrição" quando o argumento é nulo, permitindo combinar apenas os filtros informados.
 */
public final class MovimentacaoSpecifications {

    private MovimentacaoSpecifications() {
    }

    public static Specification<Movimentacao> doTipo(TipoMovimentacao tipo) {
        return (root, query, cb) -> tipo == null ? null : cb.equal(root.get("tipo"), tipo);
    }

    public static Specification<Movimentacao> daCategoria(Long categoriaId) {
        return (root, query, cb) -> categoriaId == null ? null : cb.equal(root.get("categoria").get("id"), categoriaId);
    }

    public static Specification<Movimentacao> aPartirDe(LocalDate dataInicio) {
        return (root, query, cb) -> dataInicio == null ? null : cb.greaterThanOrEqualTo(root.get("data"), dataInicio);
    }

    public static Specification<Movimentacao> ate(LocalDate dataFim) {
        return (root, query, cb) -> dataFim == null ? null : cb.lessThanOrEqualTo(root.get("data"), dataFim);
    }
}
