package br.com.controlefinanceiro.controller;

import br.com.controlefinanceiro.dto.DespesasPorCategoriaResponse;
import br.com.controlefinanceiro.dto.EvolucaoMensalResponse;
import br.com.controlefinanceiro.dto.IndicadoresMesResponse;
import br.com.controlefinanceiro.service.DashboardService;
import java.time.YearMonth;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints de leitura do dashboard (contracts/dashboard-api.yaml da 003). */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/indicadores")
    public IndicadoresMesResponse indicadores(@RequestParam(required = false) YearMonth mes) {
        return dashboardService.indicadores(mes);
    }

    @GetMapping("/evolucao")
    public EvolucaoMensalResponse evolucao(@RequestParam(required = false) YearMonth mes) {
        return dashboardService.evolucao(mes);
    }

    @GetMapping("/despesas-por-categoria")
    public DespesasPorCategoriaResponse despesasPorCategoria(@RequestParam(required = false) YearMonth mes) {
        return dashboardService.despesasPorCategoria(mes);
    }
}
