import { http } from './http'

const RECURSO = '/api/categorias'

export const categoriaApi = {
  async listar(tipo) {
    const resposta = await http.get(RECURSO, { params: tipo ? { tipo } : undefined })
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
