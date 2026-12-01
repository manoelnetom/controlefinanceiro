import { http } from './http'

const RECURSO = '/api/movimentacoes'

/** Remove parâmetros vazios para não enviá-los na URL. */
function semVazios(parametros) {
  return Object.fromEntries(Object.entries(parametros).filter(([, valor]) => valor !== '' && valor != null))
}

/**
 * Cliente da API de movimentações (contracts/movimentacoes-api.yaml da 002).
 * Movimentação: { id, descricao, valor: number, data: 'AAAA-MM-DD', tipo, categoriaId, categoriaNome }
 */
export const movimentacaoApi = {
  async listar({ tipo, categoriaId, dataInicio, dataFim, limite } = {}) {
    const resposta = await http.get(RECURSO, { params: semVazios({ tipo, categoriaId, dataInicio, dataFim, limite }) })
    return resposta.data
  },

  /** Resumo do período (somente datas — os filtros de tipo/categoria não se aplicam). */
  async resumo({ dataInicio, dataFim } = {}) {
    const resposta = await http.get(`${RECURSO}/resumo`, { params: semVazios({ dataInicio, dataFim }) })
    return resposta.data
  },

  async buscarPorId(id) {
    const resposta = await http.get(`${RECURSO}/${id}`)
    return resposta.data
  },

  async criar(dados) {
    const resposta = await http.post(RECURSO, dados)
    return resposta.data
  },

  async alterar(id, dados) {
    const resposta = await http.put(`${RECURSO}/${id}`, dados)
    return resposta.data
  },

  async excluir(id) {
    await http.delete(`${RECURSO}/${id}`)
  },
}
