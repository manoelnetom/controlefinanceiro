package br.com.controlefinanceiro.repository;

import br.com.controlefinanceiro.model.Movimentacao;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimentacaoRepository extends JpaRepository<Movimentacao, Long> {

    boolean existsByCategoriaId(Long categoriaId);
}
