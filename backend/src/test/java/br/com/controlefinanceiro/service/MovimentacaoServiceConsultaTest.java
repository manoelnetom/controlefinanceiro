package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.controlefinanceiro.dto.FiltroMovimentacoes;
import br.com.controlefinanceiro.dto.MovimentacaoResponse;
import br.com.controlefinanceiro.exception.CategoriaReferenciadaInexistenteException;
import br.com.controlefinanceiro.exception.MovimentacaoNaoEncontradaException;
import br.com.controlefinanceiro.exception.PeriodoInvalidoException;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.Movimentacao;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.repository.CategoriaRepository;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class MovimentacaoServiceConsultaTest {

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private MovimentacaoService movimentacaoService;

    private final Categoria alimentacao = new Categoria("Alimentação", TipoMovimentacao.DESPESA, null);

    @Test
    @SuppressWarnings("unchecked")
    void listarOrdenaPorDataEIdDecrescentes() {
        when(movimentacaoRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(
                new Movimentacao("Supermercado", new BigDecimal("350.75"), LocalDate.of(2026, 11, 10),
                        TipoMovimentacao.DESPESA, alimentacao)));

        List<MovimentacaoResponse> lista = movimentacaoService.listar(new FiltroMovimentacoes(null, null, null, null));

        ArgumentCaptor<Sort> ordenacao = ArgumentCaptor.forClass(Sort.class);
        verify(movimentacaoRepository).findAll(any(Specification.class), ordenacao.capture());
        assertThat(ordenacao.getValue()).isEqualTo(Sort.by(Sort.Order.desc("data"), Sort.Order.desc("id")));
        assertThat(lista).extracting(MovimentacaoResponse::categoriaNome).containsExactly("Alimentação");
    }

    @Test
    @SuppressWarnings("unchecked")
    void recusaPeriodoComDataInicialPosteriorAFinal() {
        assertThatThrownBy(() -> movimentacaoService.listar(new FiltroMovimentacoes(null, null,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 11, 1))))
                .isInstanceOf(PeriodoInvalidoException.class);
        verify(movimentacaoRepository, never()).findAll(any(Specification.class), any(Sort.class));
    }

    @Test
    void recusaFiltroPorCategoriaInexistente() {
        when(categoriaRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> movimentacaoService.listar(new FiltroMovimentacoes(null, 99L, null, null)))
                .isInstanceOf(CategoriaReferenciadaInexistenteException.class);
    }

    @Test
    void buscarPorIdRetornaAMovimentacao() {
        when(movimentacaoRepository.findComCategoriaById(5L)).thenReturn(Optional.of(new Movimentacao("Feira",
                new BigDecimal("42.00"), LocalDate.of(2026, 11, 3), TipoMovimentacao.DESPESA, alimentacao)));

        assertThat(movimentacaoService.buscarPorId(5L).descricao()).isEqualTo("Feira");
    }

    @Test
    void buscarPorIdInexistenteLancaNaoEncontrada() {
        when(movimentacaoRepository.findComCategoriaById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> movimentacaoService.buscarPorId(99L))
                .isInstanceOf(MovimentacaoNaoEncontradaException.class)
                .hasMessage("Movimentação com identificador 99 não encontrada.");
    }

    @Test
    @SuppressWarnings("unchecked")
    void listarComLimiteUsaConsultaPaginadaNaMesmaOrdem() {
        when(movimentacaoRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(
                List.of(new Movimentacao("Feira", new BigDecimal("42.00"), LocalDate.of(2026, 11, 3),
                        TipoMovimentacao.DESPESA, alimentacao))));

        List<MovimentacaoResponse> lista = movimentacaoService.listar(new FiltroMovimentacoes(null, null, null, null), 5);

        ArgumentCaptor<Pageable> pagina = ArgumentCaptor.forClass(Pageable.class);
        verify(movimentacaoRepository).findAll(any(Specification.class), pagina.capture());
        assertThat(pagina.getValue()).isEqualTo(
                PageRequest.of(0, 5, Sort.by(Sort.Order.desc("data"), Sort.Order.desc("id"))));
        assertThat(lista).hasSize(1);
        verify(movimentacaoRepository, never()).findAll(any(Specification.class), any(Sort.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void listarSemLimiteMantemAConsultaOrdenada() {
        when(movimentacaoRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of());

        movimentacaoService.listar(new FiltroMovimentacoes(null, null, null, null), null);

        verify(movimentacaoRepository, never()).findAll(any(Specification.class), any(Pageable.class));
    }
}
