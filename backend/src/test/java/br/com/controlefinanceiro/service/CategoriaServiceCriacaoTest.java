package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.controlefinanceiro.dto.CategoriaCriacaoRequest;
import br.com.controlefinanceiro.dto.CategoriaResponse;
import br.com.controlefinanceiro.exception.CategoriaDuplicadaException;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.repository.CategoriaRepository;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceCriacaoTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    @InjectMocks
    private CategoriaService categoriaService;

    @BeforeEach
    void configurarSave() {
        org.mockito.Mockito.lenient().when(categoriaRepository.save(any(Categoria.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));
    }

    @Test
    void criaCategoriaDeReceita() {
        CategoriaResponse resposta = categoriaService.criar(
                new CategoriaCriacaoRequest("Salário", TipoMovimentacao.RECEITA, null));

        assertThat(resposta.nome()).isEqualTo("Salário");
        assertThat(resposta.tipo()).isEqualTo(TipoMovimentacao.RECEITA);
        assertThat(resposta.descricao()).isNull();
        verify(categoriaRepository).save(any(Categoria.class));
    }

    @Test
    void criaCategoriaDeDespesaComDescricao() {
        CategoriaResponse resposta = categoriaService.criar(
                new CategoriaCriacaoRequest("Alimentação", TipoMovimentacao.DESPESA, "Mercado e restaurantes"));

        assertThat(resposta.tipo()).isEqualTo(TipoMovimentacao.DESPESA);
        assertThat(resposta.descricao()).isEqualTo("Mercado e restaurantes");
    }

    @Test
    void removeEspacosEConverteDescricaoEmBrancoEmNull() {
        CategoriaResponse resposta = categoriaService.criar(
                new CategoriaCriacaoRequest("  Lazer  ", TipoMovimentacao.DESPESA, "   "));

        assertThat(resposta.nome()).isEqualTo("Lazer");
        assertThat(resposta.descricao()).isNull();
    }

    @Test
    void recusaNomeDuplicadoNoMesmoTipoIgnorandoAcentosEMaiusculas() {
        when(categoriaRepository.existsByNomeNormalizadoAndTipo("alimentacao", TipoMovimentacao.DESPESA))
                .thenReturn(true);

        assertThatThrownBy(() -> categoriaService.criar(
                new CategoriaCriacaoRequest(" ALIMENTACAO ", TipoMovimentacao.DESPESA, null)))
                .isInstanceOf(CategoriaDuplicadaException.class)
                .hasMessage("Já existe uma categoria do tipo DESPESA com o nome \"ALIMENTACAO\".");
        verify(categoriaRepository, never()).save(any());
    }

    @Test
    void permiteMesmoNomeEmTipoDiferente() {
        when(categoriaRepository.existsByNomeNormalizadoAndTipo("investimentos", TipoMovimentacao.RECEITA))
                .thenReturn(false);

        CategoriaResponse resposta = categoriaService.criar(
                new CategoriaCriacaoRequest("Investimentos", TipoMovimentacao.RECEITA, null));

        assertThat(resposta.tipo()).isEqualTo(TipoMovimentacao.RECEITA);
        verify(categoriaRepository, never())
                .existsByNomeNormalizadoAndTipo("investimentos", TipoMovimentacao.DESPESA);
    }
}
