package br.com.controlefinanceiro.repository;

import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    boolean existsByNomeNormalizadoAndTipo(String nomeNormalizado, TipoMovimentacao tipo);

    boolean existsByNomeNormalizadoAndTipoAndIdNot(String nomeNormalizado, TipoMovimentacao tipo, Long id);

    List<Categoria> findAllByOrderByNomeNormalizadoAscNomeAscIdAsc();

    List<Categoria> findByTipoOrderByNomeNormalizadoAscNomeAscIdAsc(TipoMovimentacao tipo);
}
