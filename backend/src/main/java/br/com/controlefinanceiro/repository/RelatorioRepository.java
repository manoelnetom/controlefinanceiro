package br.com.controlefinanceiro.repository;

import br.com.controlefinanceiro.dto.TotalCategoriaTipo;
import br.com.controlefinanceiro.dto.TotalPorTipo;
import br.com.controlefinanceiro.model.Movimentacao;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/** Consultas agregadas dos relatórios, com os filtros opcionais da 002 (research R2). */
public interface RelatorioRepository {

    /** Soma e quantidade por tipo; tipos sem movimentação não aparecem. */
    List<TotalPorTipo> totaisPorTipo(Specification<Movimentacao> filtro);

    /** Soma e quantidade por categoria e tipo, em ordem decrescente de valor e depois por nome. */
    List<TotalCategoriaTipo> totaisPorCategoria(Specification<Movimentacao> filtro);
}
