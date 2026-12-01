import { http } from './http'

const RECURSO = '/api/dashboard'

/**
 * Cliente da API do dashboard (specs/003-dashboard-financeiro/contracts/dashboard-api.yaml).
 * Todos os endpoints recebem `mes` no formato AAAA-MM.
 */
export const dashboardApi = {
  async indicadores(mes) {
    const resposta = await http.get(`${RECURSO}/indicadores`, { params: { mes } })
    return resposta.data
  },

  async evolucao(mes) {
    const resposta = await http.get(`${RECURSO}/evolucao`, { params: { mes } })
    return resposta.data
  },

  async despesasPorCategoria(mes) {
    const resposta = await http.get(`${RECURSO}/despesas-por-categoria`, { params: { mes } })
    return resposta.data
  },
}
