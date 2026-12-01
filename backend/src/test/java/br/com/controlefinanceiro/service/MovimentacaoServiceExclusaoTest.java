package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.controlefinanceiro.exception.MovimentacaoNaoEncontradaException;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.Movimentacao;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.repository.CategoriaRepository;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MovimentacaoServiceExclusaoTest {

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private MovimentacaoService movimentacaoService;

    @Test
    void excluiMovimentacaoExistente() {
        Movimentacao feira = new Movimentacao("Feira", new BigDecimal("42.00"), LocalDate.of(2026, 11, 3),
                TipoMovimentacao.DESPESA, new Categoria("Alimentação", TipoMovimentacao.DESPESA, null));
        when(movimentacaoRepository.findComCategoriaById(5L)).thenReturn(Optional.of(feira));

        movimentacaoService.excluir(5L);

        verify(movimentacaoRepository).delete(feira);
    }

    @Test
    void movimentacaoInexistenteLancaNaoEncontrada() {
        when(movimentacaoRepository.findComCategoriaById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> movimentacaoService.excluir(99L))
                .isInstanceOf(MovimentacaoNaoEncontradaException.class);
        verify(movimentacaoRepository, never()).delete(any(Movimentacao.class));
    }
}
