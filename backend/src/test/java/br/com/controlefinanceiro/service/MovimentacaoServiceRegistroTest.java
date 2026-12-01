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
class MovimentacaoServiceRegistroTest {

    private static final Long SALARIO_ID = 1L;
    private static final Long ALIMENTACAO_ID = 2L;

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private MovimentacaoService movimentacaoService;

    @BeforeEach
    void configurar() {
        lenient().when(categoriaRepository.findById(SALARIO_ID))
                .thenReturn(Optional.of(new Categoria("Salário", TipoMovimentacao.RECEITA, null)));
        lenient().when(categoriaRepository.findById(ALIMENTACAO_ID))
                .thenReturn(Optional.of(new Categoria("Alimentação", TipoMovimentacao.DESPESA, null)));
        lenient().when(movimentacaoRepository.save(any(Movimentacao.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));
    }

    private static MovimentacaoRequest requisicao(TipoMovimentacao tipo, Long categoriaId, LocalDate data) {
        return new MovimentacaoRequest("Lançamento", new BigDecimal("350.75"), data, tipo, categoriaId);
    }

    @Test
    void registraReceitaComCategoriaDeReceita() {
        MovimentacaoResponse resposta = movimentacaoService.registrar(
                requisicao(TipoMovimentacao.RECEITA, SALARIO_ID, LocalDate.of(2026, 11, 5)));

        assertThat(resposta.tipo()).isEqualTo(TipoMovimentacao.RECEITA);
        assertThat(resposta.categoriaNome()).isEqualTo("Salário");
        assertThat(resposta.valor()).isEqualByComparingTo("350.75");
        verify(movimentacaoRepository).save(any(Movimentacao.class));
    }

    @Test
    void registraDespesaComCategoriaDeDespesa() {
        MovimentacaoResponse resposta = movimentacaoService.registrar(
                requisicao(TipoMovimentacao.DESPESA, ALIMENTACAO_ID, LocalDate.of(2026, 11, 10)));

        assertThat(resposta.tipo()).isEqualTo(TipoMovimentacao.DESPESA);
        assertThat(resposta.categoriaNome()).isEqualTo("Alimentação");
    }

    @Test
    void recusaCategoriaInexistente() {
        when(categoriaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> movimentacaoService.registrar(
                requisicao(TipoMovimentacao.DESPESA, 99L, LocalDate.of(2026, 11, 10))))
                .isInstanceOf(CategoriaReferenciadaInexistenteException.class)
                .hasMessage("Categoria com identificador 99 não encontrada.");
        verify(movimentacaoRepository, never()).save(any());
    }

    @Test
    void recusaReceitaComCategoriaDeDespesa() {
        assertThatThrownBy(() -> movimentacaoService.registrar(
                requisicao(TipoMovimentacao.RECEITA, ALIMENTACAO_ID, LocalDate.of(2026, 11, 10))))
                .isInstanceOf(CategoriaIncompativelException.class)
                .hasMessage("A categoria \"Alimentação\" é do tipo DESPESA e não pode ser usada em uma "
                        + "movimentação do tipo RECEITA.");
        verify(movimentacaoRepository, never()).save(any());
    }

    @Test
    void recusaDespesaComCategoriaDeReceita() {
        assertThatThrownBy(() -> movimentacaoService.registrar(
                requisicao(TipoMovimentacao.DESPESA, SALARIO_ID, LocalDate.of(2026, 11, 10))))
                .isInstanceOf(CategoriaIncompativelException.class);
        verify(movimentacaoRepository, never()).save(any());
    }

    @Test
    void aceitaDatasPassadasEFuturas() {
        assertThat(movimentacaoService.registrar(
                requisicao(TipoMovimentacao.DESPESA, ALIMENTACAO_ID, LocalDate.of(2020, 1, 15))).data())
                .isEqualTo(LocalDate.of(2020, 1, 15));
        assertThat(movimentacaoService.registrar(
                requisicao(TipoMovimentacao.DESPESA, ALIMENTACAO_ID, LocalDate.of(2030, 6, 1))).data())
                .isEqualTo(LocalDate.of(2030, 6, 1));
    }
}
