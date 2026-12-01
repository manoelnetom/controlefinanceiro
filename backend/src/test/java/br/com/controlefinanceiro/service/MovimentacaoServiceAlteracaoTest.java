package br.com.controlefinanceiro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.controlefinanceiro.dto.MovimentacaoRequest;
import br.com.controlefinanceiro.dto.MovimentacaoResponse;
import br.com.controlefinanceiro.exception.CategoriaIncompativelException;
import br.com.controlefinanceiro.exception.CategoriaReferenciadaInexistenteException;
import br.com.controlefinanceiro.exception.MovimentacaoNaoEncontradaException;
import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.Movimentacao;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.repository.CategoriaRepository;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MovimentacaoServiceAlteracaoTest {

    private static final Long ID = 7L;
    private static final Long ALIMENTACAO_ID = 2L;
    private static final Long FREELANCE_ID = 3L;

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private MovimentacaoService movimentacaoService;

    private final Categoria alimentacao = new Categoria("Alimentação", TipoMovimentacao.DESPESA, null);
    private final Categoria freelance = new Categoria("Freelance", TipoMovimentacao.RECEITA, null);
    private Movimentacao supermercado;

    @BeforeEach
    void configurar() {
        supermercado = new Movimentacao("Supermercado", new BigDecimal("350.75"), LocalDate.of(2026, 11, 10),
                TipoMovimentacao.DESPESA, alimentacao);
        lenient().when(movimentacaoRepository.findComCategoriaById(ID)).thenReturn(Optional.of(supermercado));
        lenient().when(categoriaRepository.findById(ALIMENTACAO_ID)).thenReturn(Optional.of(alimentacao));
        lenient().when(categoriaRepository.findById(FREELANCE_ID)).thenReturn(Optional.of(freelance));
    }

    private void assertNaoAlterada() {
        assertThat(supermercado.getValor()).isEqualByComparingTo("350.75");
        assertThat(supermercado.getTipo()).isEqualTo(TipoMovimentacao.DESPESA);
        assertThat(supermercado.getCategoria()).isSameAs(alimentacao);
    }

    @Test
    void alteraTodosOsCampos() {
        MovimentacaoResponse resposta = movimentacaoService.alterar(ID, new MovimentacaoRequest("Mercado do mês",
                new BigDecimal("420.00"), LocalDate.of(2026, 11, 12), TipoMovimentacao.DESPESA, ALIMENTACAO_ID));

        assertThat(resposta.descricao()).isEqualTo("Mercado do mês");
        assertThat(resposta.valor()).isEqualByComparingTo("420.00");
        assertThat(resposta.data()).isEqualTo(LocalDate.of(2026, 11, 12));
    }

    @Test
    void trocaDeTipoComCategoriaCompativelEhAceita() {
        MovimentacaoResponse resposta = movimentacaoService.alterar(ID, new MovimentacaoRequest("Venda",
                new BigDecimal("100.00"), LocalDate.of(2026, 11, 12), TipoMovimentacao.RECEITA, FREELANCE_ID));

        assertThat(resposta.tipo()).isEqualTo(TipoMovimentacao.RECEITA);
        assertThat(resposta.categoriaNome()).isEqualTo("Freelance");
    }

    @Test
    void trocaDeTipoMantendoCategoriaAntigaEhRecusadaSemAlterar() {
        assertThatThrownBy(() -> movimentacaoService.alterar(ID, new MovimentacaoRequest("Venda",
                new BigDecimal("100.00"), LocalDate.of(2026, 11, 12), TipoMovimentacao.RECEITA, ALIMENTACAO_ID)))
                .isInstanceOf(CategoriaIncompativelException.class);
        assertNaoAlterada();
    }

    @Test
    void categoriaInexistenteEhRecusadaSemAlterar() {
        when(categoriaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> movimentacaoService.alterar(ID, new MovimentacaoRequest("X",
                new BigDecimal("1.00"), LocalDate.of(2026, 11, 12), TipoMovimentacao.DESPESA, 99L)))
                .isInstanceOf(CategoriaReferenciadaInexistenteException.class);
        assertNaoAlterada();
    }

    @Test
    void movimentacaoInexistenteLancaNaoEncontrada() {
        when(movimentacaoRepository.findComCategoriaById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> movimentacaoService.alterar(99L, new MovimentacaoRequest("X",
                new BigDecimal("1.00"), LocalDate.of(2026, 11, 12), TipoMovimentacao.DESPESA, ALIMENTACAO_ID)))
                .isInstanceOf(MovimentacaoNaoEncontradaException.class);
        verify(categoriaRepository, never()).findById(any());
    }
}
