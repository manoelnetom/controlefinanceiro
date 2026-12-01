import { http } from './http'

const RECURSO = '/api/relatorios'

/** Remove parâmetros vazios para não enviá-los na URL. */
function semVazios(parametros) {
  return Object.fromEntries(Object.entries(parametros).filter(([, valor]) => valor !== '' && valor != null))
}

function parametros({ dataInicio, dataFim, tipo, categoriaId }, extras = {}) {
  return semVazios({ dataInicio, dataFim, tipo, categoriaId, ...extras })
}

/** Em downloads (`responseType: 'blob'`) o Problem Details também chega como Blob: converte para objeto. */
async function lerProblemaDoBlob(erro) {
  const dados = erro?.response?.data
  if (typeof Blob !== 'undefined' && dados instanceof Blob) {
    try {
      erro.response.data = JSON.parse(await dados.text())
    } catch {
      // corpo não é JSON: mantém o erro original (tratado como falha genérica)
    }
  }
  return erro
}

/**
 * Cliente da API de relatórios (contracts/relatorios-api.yaml da 004). Todos recebem os mesmos
 * filtros { dataInicio, dataFim, tipo, categoriaId } — os filtros valem para todas as seções.
 */
export const relatorioApi = {
  async resumo(filtros) {
    return (await http.get(`${RECURSO}/resumo`, { params: parametros(filtros) })).data
  },

  async categorias(filtros) {
    return (await http.get(`${RECURSO}/categorias`, { params: parametros(filtros) })).data
  },

  /** Sem referência, a API sugere o período anterior de mesma duração. */
  async comparacao(filtros, { referenciaInicio, referenciaFim } = {}) {
    return (
      await http.get(`${RECURSO}/comparacao`, { params: parametros(filtros, { referenciaInicio, referenciaFim }) })
    ).data
  },

  async movimentacoes(filtros, pagina = 0) {
    return (await http.get(`${RECURSO}/movimentacoes`, { params: parametros(filtros, { pagina }) })).data
  },

  /** formato 'csv' (com `secao`) ou 'pdf' (com referência opcional) → { blob, contentDisposition }. */
  async exportar(formato, filtros, { secao, referenciaInicio, referenciaFim } = {}) {
    try {
      const resposta = await http.get(`${RECURSO}/exportacao.${formato}`, {
        params: parametros(filtros, formato === 'csv' ? { secao } : { referenciaInicio, referenciaFim }),
        responseType: 'blob',
      })
      return { blob: resposta.data, contentDisposition: resposta.headers['content-disposition'] }
    } catch (erro) {
      throw await lerProblemaDoBlob(erro)
    }
  },
}
