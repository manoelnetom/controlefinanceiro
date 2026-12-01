package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.controlefinanceiro.dto.CategoriaAlteracaoRequest;
import br.com.controlefinanceiro.dto.CategoriaResponse;
import br.com.controlefinanceiro.exception.CategoriaDuplicadaException;
import br.com.controlefinanceiro.exception.CategoriaNaoEncontradaException;
import br.com.controlefinanceiro.exception.TipoImutavelException;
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
class CategoriaServiceAlteracaoTest {

    private static final Long ID = 5L;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    @InjectMocks
    private CategoriaService categoriaService;

    private Categoria mercado() {
        Categoria mercado = new Categoria("Mercado", TipoMovimentacao.DESPESA, null);
        when(categoriaRepository.findById(ID)).thenReturn(Optional.of(mercado));
        return mercado;
    }

    @Test
    void alteraNomeEDescricaoMantendoOTipo() {
        Categoria mercado = mercado();

        CategoriaResponse resposta = categoriaService.alterar(ID,
                new CategoriaAlteracaoRequest("Supermercado", "Compras do mês", null));

        assertThat(resposta.nome()).isEqualTo("Supermercado");
        assertThat(resposta.descricao()).isEqualTo("Compras do mês");
        assertThat(resposta.tipo()).isEqualTo(TipoMovimentacao.DESPESA);
        assertThat(mercado.getNomeNormalizado()).isEqualTo("supermercado");
    }

    @Test
    void recusaTipoDiferenteDoAtual() {
        Categoria mercado = mercado();

        assertThatThrownBy(() -> categoriaService.alterar(ID,
                new CategoriaAlteracaoRequest("Supermercado", null, TipoMovimentacao.RECEITA)))
                .isInstanceOf(TipoImutavelException.class)
                .hasMessage("O tipo da categoria não pode ser alterado após a criação.");
        assertThat(mercado.getNome()).isEqualTo("Mercado");
    }

    @Test
    void aceitaTipoIgualAoAtual() {
        mercado();

        CategoriaResponse resposta = categoriaService.alterar(ID,
                new CategoriaAlteracaoRequest("Supermercado", null, TipoMovimentacao.DESPESA));

        assertThat(resposta.nome()).isEqualTo("Supermercado");
    }

    @Test
    void verificaDuplicidadeIgnorandoAPropriaCategoria() {
        mercado();
        when(categoriaRepository.existsByNomeNormalizadoAndTipoAndIdNot("mercado", TipoMovimentacao.DESPESA, ID))
                .thenReturn(false);

        CategoriaResponse resposta = categoriaService.alterar(ID, new CategoriaAlteracaoRequest("MERCADO", null, null));

        assertThat(resposta.nome()).isEqualTo("MERCADO");
    }

    @Test
    void recusaNomeDeOutraCategoriaDoMesmoTipo() {
        Categoria mercado = mercado();
        when(categoriaRepository.existsByNomeNormalizadoAndTipoAndIdNot("lazer", TipoMovimentacao.DESPESA, ID))
                .thenReturn(true);

        assertThatThrownBy(() -> categoriaService.alterar(ID, new CategoriaAlteracaoRequest("Lazer", null, null)))
                .isInstanceOf(CategoriaDuplicadaException.class);
        assertThat(mercado.getNome()).isEqualTo("Mercado");
    }

    @Test
    void categoriaInexistenteLancaNaoEncontrada() {
        when(categoriaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoriaService.alterar(99L, new CategoriaAlteracaoRequest("X", null, null)))
                .isInstanceOf(CategoriaNaoEncontradaException.class);
        verify(categoriaRepository, never()).existsByNomeNormalizadoAndTipoAndIdNot(anyString(), any(), anyLong());
    }
}
