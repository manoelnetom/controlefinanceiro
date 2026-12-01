package br.com.controlefinanceiro.service;

import br.com.controlefinanceiro.dto.ComparacaoPeriodosResponse;
import br.com.controlefinanceiro.dto.Diferenca;
import br.com.controlefinanceiro.dto.FiltroRelatorio;
import br.com.controlefinanceiro.dto.ResumoRelatorioResponse;
import br.com.controlefinanceiro.exception.ReferenciaIncompletaException;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

/**
 * Comparação entre períodos (RF05): os dois resumos usam os mesmos filtros e o mesmo cálculo
 * (RN07); diferenças absolutas e variações pela regra única {@link CalculoVariacao} (RN08).
 */
@Service
public class ComparacaoService {

    private final RelatorioService relatorioService;

    public ComparacaoService(RelatorioService relatorioService) {
        this.relatorioService = relatorioService;
    }

    /** Sem referência → período anterior de mesma duração (FR-014); só uma data → erro. */
    public ComparacaoPeriodosResponse comparar(FiltroRelatorio filtro, LocalDate referenciaInicio,
                                               LocalDate referenciaFim) {
        if (referenciaInicio == null && referenciaFim != null) {
            throw new ReferenciaIncompletaException("referenciaInicio");
        }
        if (referenciaInicio != null && referenciaFim == null) {
            throw new ReferenciaIncompletaException("referenciaFim");
        }
        ResumoRelatorioResponse analisado = relatorioService.resumo(filtro);
        FiltroRelatorio filtroReferencia = referenciaInicio != null
                ? filtro.comPeriodo(referenciaInicio, referenciaFim)
                : sugerida(filtro);
        ResumoRelatorioResponse referencia = relatorioService.resumo(filtroReferencia);
        return new ComparacaoPeriodosResponse(analisado, referencia,
                diferenca(analisado.totalReceitas(), referencia.totalReceitas()),
                diferenca(analisado.totalDespesas(), referencia.totalDespesas()),
                diferenca(analisado.saldo(), referencia.saldo()));
    }

    private static FiltroRelatorio sugerida(FiltroRelatorio filtro) {
        PeriodoUtil.Periodo periodo = PeriodoUtil.anteriorDeMesmaDuracao(filtro.dataInicio(), filtro.dataFim());
        return filtro.comPeriodo(periodo.inicio(), periodo.fim());
    }

    private static Diferenca diferenca(BigDecimal analisado, BigDecimal referencia) {
        return new Diferenca(analisado.subtract(referencia), CalculoVariacao.percentual(analisado, referencia));
    }
}
