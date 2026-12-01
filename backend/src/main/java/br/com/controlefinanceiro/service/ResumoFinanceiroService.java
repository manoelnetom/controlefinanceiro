package br.com.controlefinanceiro.service;

import br.com.controlefinanceiro.dto.ResumoFinanceiroResponse;
import br.com.controlefinanceiro.dto.TotaisPeriodo;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consolida as movimentações de um período (RF09, RN09, RN10). Os totais são calculados no banco;
 * aqui apenas o saldo é derivado, sempre com BigDecimal. Reutilizável pelo futuro dashboard.
 */
@Service
@Transactional(readOnly = true)
public class ResumoFinanceiroService {

    /** Limites usados quando o período não é informado (intervalo válido no PostgreSQL). */
    static final LocalDate INICIO_DO_HISTORICO = LocalDate.of(1, 1, 1);
    static final LocalDate FIM_DO_HISTORICO = LocalDate.of(9999, 12, 31);

    private final MovimentacaoRepository movimentacaoRepository;

    public ResumoFinanceiroService(MovimentacaoRepository movimentacaoRepository) {
        this.movimentacaoRepository = movimentacaoRepository;
    }

    /** Totais do período (inclusive); datas nulas significam período sem limite (FR-012). */
    public ResumoFinanceiroResponse resumir(LocalDate dataInicio, LocalDate dataFim) {
        MovimentacaoService.validarPeriodo(dataInicio, dataFim);
        TotaisPeriodo totais = movimentacaoRepository.totaisNoPeriodo(
                dataInicio != null ? dataInicio : INICIO_DO_HISTORICO,
                dataFim != null ? dataFim : FIM_DO_HISTORICO);
        return new ResumoFinanceiroResponse(dataInicio, dataFim, totais.receitas(), totais.despesas(),
                totais.receitas().subtract(totais.despesas()));
    }
}
