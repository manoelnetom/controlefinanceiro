package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.controlefinanceiro.exception.CategoriaEmUsoException;
import br.com.controlefinanceiro.exception.CategoriaNaoEncontradaException;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.repository.CategoriaRepository;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceExclusaoTest {

    private static final Long ID = 3L;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    @InjectMocks
    private CategoriaService categoriaService;

    @Test
    void excluiCategoriaSemMovimentacoes() {
        Categoria lazer = new Categoria("Lazer", TipoMovimentacao.DESPESA, null);
        when(categoriaRepository.findById(ID)).thenReturn(Optional.of(lazer));
        when(movimentacaoRepository.existsByCategoriaId(ID)).thenReturn(false);

        categoriaService.excluir(ID);

        verify(categoriaRepository).delete(lazer);
    }

    @Test
    void recusaExcluirCategoriaComMovimentacoes() {
        when(categoriaRepository.findById(ID)).thenReturn(Optional.of(new Categoria("Mercado", TipoMovimentacao.DESPESA, null)));
        when(movimentacaoRepository.existsByCategoriaId(ID)).thenReturn(true);

        assertThatThrownBy(() -> categoriaService.excluir(ID))
                .isInstanceOf(CategoriaEmUsoException.class)
                .hasMessage("A categoria \"Mercado\" possui movimentações associadas e não pode ser excluída.");
        verify(categoriaRepository, never()).delete(any());
    }

    @Test
    void categoriaInexistenteLancaNaoEncontrada() {
        when(categoriaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoriaService.excluir(99L))
                .isInstanceOf(CategoriaNaoEncontradaException.class);
        verify(categoriaRepository, never()).delete(any());
    }
}
