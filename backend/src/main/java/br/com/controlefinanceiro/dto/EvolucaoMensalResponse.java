package br.com.controlefinanceiro.dto;

import java.time.YearMonth;
import java.util.List;

/** Sempre 6 meses em ordem cronológica, terminando em {@code mesFinal} (FR-006). */
public record EvolucaoMensalResponse(YearMonth mesFinal, List<MesResumo> meses) {
}
