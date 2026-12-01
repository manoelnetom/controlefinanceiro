package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.controlefinanceiro.dto.CategoriaResponse;
import br.com.controlefinanceiro.exception.CategoriaNaoEncontradaException;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.repository.CategoriaRepository;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceConsultaTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    @InjectMocks
    private CategoriaService categoriaService;

    @Test
    void listarSemFiltroRetornaTodasOrdenadas() {
        when(categoriaRepository.findAllByOrderByNomeNormalizadoAscNomeAscIdAsc()).thenReturn(List.of(
                new Categoria("Água", TipoMovimentacao.DESPESA, null),
                new Categoria("Salário", TipoMovimentacao.RECEITA, null)));

        List<CategoriaResponse> categorias = categoriaService.listar(null);

        assertThat(categorias).extracting(CategoriaResponse::nome).containsExactly("Água", "Salário");
        verify(categoriaRepository, never()).findByTipoOrderByNomeNormalizadoAscNomeAscIdAsc(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void listarComFiltroUsaConsultaPorTipo() {
        when(categoriaRepository.findByTipoOrderByNomeNormalizadoAscNomeAscIdAsc(TipoMovimentacao.RECEITA))
                .thenReturn(List.of(new Categoria("Salário", TipoMovimentacao.RECEITA, null)));

        List<CategoriaResponse> categorias = categoriaService.listar(TipoMovimentacao.RECEITA);

        assertThat(categorias).extracting(CategoriaResponse::tipo).containsOnly(TipoMovimentacao.RECEITA);
        verify(categoriaRepository, never()).findAllByOrderByNomeNormalizadoAscNomeAscIdAsc();
    }

    @Test
    void buscarPorIdRetornaACategoria() {
        when(categoriaRepository.findById(7L))
                .thenReturn(Optional.of(new Categoria("Lazer", TipoMovimentacao.DESPESA, "Cinema")));

        CategoriaResponse resposta = categoriaService.buscarPorId(7L);

        assertThat(resposta.nome()).isEqualTo("Lazer");
        assertThat(resposta.descricao()).isEqualTo("Cinema");
    }

    @Test
    void buscarPorIdInexistenteLancaNaoEncontrada() {
        when(categoriaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoriaService.buscarPorId(99L))
                .isInstanceOf(CategoriaNaoEncontradaException.class)
                .hasMessage("Categoria com identificador 99 não encontrada.");
    }
}
