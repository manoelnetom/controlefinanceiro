package br.com.controlefinanceiro.service;

import br.com.controlefinanceiro.dto.DespesasPorCategoriaResponse;
import br.com.controlefinanceiro.dto.EvolucaoMensalResponse;
import br.com.controlefinanceiro.dto.IndicadorResponse;
import br.com.controlefinanceiro.dto.IndicadorSaldoResponse;
import br.com.controlefinanceiro.dto.IndicadoresMesResponse;
import br.com.controlefinanceiro.dto.MesResumo;
import br.com.controlefinanceiro.dto.ResumoFinanceiroResponse;
import br.com.controlefinanceiro.dto.Tendencia;
import br.com.controlefinanceiro.dto.TotalMensalPorTipo;
import br.com.controlefinanceiro.dto.TotalPorCategoria;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consolida as movimentações para o dashboard (somente leitura). Os totais do mês reutilizam o
 * resumo financeiro da funcionalidade 002; aqui ficam apenas as regras próprias do dashboard.
 */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);
    static final int MESES_DA_EVOLUCAO = 6;

    private final ResumoFinanceiroService resumoFinanceiroService;
    private final MovimentacaoRepository movimentacaoRepository;
    private final Clock relogio;

    public DashboardService(ResumoFinanceiroService resumoFinanceiroService,
                            MovimentacaoRepository movimentacaoRepository, Clock relogio) {
        this.resumoFinanceiroService = resumoFinanceiroService;
        this.movimentacaoRepository = movimentacaoRepository;
        this.relogio = relogio;
    }

    /** Mês informado ou, se ausente, o mês corrente (FR-004). */
    YearMonth mesOuCorrente(YearMonth mes) {
        return mes != null ? mes : YearMonth.now(relogio);
    }

    /**
     * Receitas, despesas e saldo do mês comparados ao mês anterior (FR-001–FR-003). Os totais vêm
     * do resumo financeiro da 002 — mesmo cálculo, mesmos valores (SC-002).
     */
    public IndicadoresMesResponse indicadores(YearMonth mes) {
        YearMonth referencia = mesOuCorrente(mes);
        ResumoFinanceiroResponse atual = resumoDoMes(referencia);
        ResumoFinanceiroResponse anterior = resumoDoMes(referencia.minusMonths(1));
        return new IndicadoresMesResponse(referencia,
                indicador(atual.totalReceitas(), anterior.totalReceitas(), Tendencia.ALTA),
                indicador(atual.totalDespesas(), anterior.totalDespesas(), Tendencia.BAIXA),
                indicadorSaldo(atual.saldo(), anterior.saldo()));
    }

    private ResumoFinanceiroResponse resumoDoMes(YearMonth mes) {
        return resumoFinanceiroService.resumir(mes.atDay(1), mes.atEndOfMonth());
    }

    /** Receitas: alta é favorável; despesas: baixa é favorável. */
    private static IndicadorResponse indicador(BigDecimal atual, BigDecimal anterior, Tendencia favoravelQuando) {
        Tendencia tendencia = tendencia(atual, anterior);
        return new IndicadorResponse(atual, anterior, variacaoPercentual(atual, anterior), tendencia,
                tendencia == Tendencia.ESTAVEL ? null : tendencia == favoravelQuando);
    }

    private static IndicadorSaldoResponse indicadorSaldo(BigDecimal atual, BigDecimal anterior) {
        Tendencia tendencia = tendencia(atual, anterior);
        return new IndicadorSaldoResponse(atual, anterior, atual.subtract(anterior), tendencia,
                tendencia == Tendencia.ESTAVEL ? null : tendencia == Tendencia.ALTA);
    }

    /** (atual − anterior) / anterior × 100, uma casa, meio para cima; nulo sem base (anterior = 0). */
    static BigDecimal variacaoPercentual(BigDecimal atual, BigDecimal anterior) {
        if (anterior.signum() == 0) {
            return null;
        }
        return atual.subtract(anterior)
                .multiply(CEM)
                .divide(anterior, MathContext.DECIMAL64)
                .setScale(1, RoundingMode.HALF_UP);
    }

    private static Tendencia tendencia(BigDecimal atual, BigDecimal anterior) {
        int comparacao = atual.compareTo(anterior);
        return comparacao > 0 ? Tendencia.ALTA : comparacao < 0 ? Tendencia.BAIXA : Tendencia.ESTAVEL;
    }

    /** Receitas, despesas e saldo dos 6 meses terminando no mês informado; vazios com zero (FR-006). */
    public EvolucaoMensalResponse evolucao(YearMonth mes) {
        YearMonth fim = mesOuCorrente(mes);
        YearMonth inicio = fim.minusMonths(MESES_DA_EVOLUCAO - 1L);
        Map<YearMonth, Map<TipoMovimentacao, BigDecimal>> totais = movimentacaoRepository
                .totaisMensaisPorTipo(inicio.atDay(1), fim.atEndOfMonth()).stream()
                .collect(Collectors.groupingBy(t -> YearMonth.of(t.ano(), t.mes()),
                        Collectors.toMap(TotalMensalPorTipo::tipo, TotalMensalPorTipo::total)));
        List<MesResumo> meses = Stream.iterate(inicio, m -> m.plusMonths(1))
                .limit(MESES_DA_EVOLUCAO)
                .map(m -> {
                    Map<TipoMovimentacao, BigDecimal> doMes = totais.getOrDefault(m, Map.of());
                    BigDecimal receitas = doMes.getOrDefault(TipoMovimentacao.RECEITA, BigDecimal.ZERO);
                    BigDecimal despesas = doMes.getOrDefault(TipoMovimentacao.DESPESA, BigDecimal.ZERO);
                    return new MesResumo(m, receitas, despesas, receitas.subtract(despesas));
                })
                .toList();
        return new EvolucaoMensalResponse(fim, meses);
    }

    /** Composição das despesas do mês: até 5 categorias + "Outras", percentuais somando 100,0 (FR-007). */
    public DespesasPorCategoriaResponse despesasPorCategoria(YearMonth mes) {
        YearMonth referencia = mesOuCorrente(mes);
        List<TotalPorCategoria> totais = movimentacaoRepository
                .despesasPorCategoria(referencia.atDay(1), referencia.atEndOfMonth());
        BigDecimal totalDespesas = totais.stream().map(TotalPorCategoria::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new DespesasPorCategoriaResponse(referencia, totalDespesas, ParticipacaoCategorias.calcular(totais));
    }
}
