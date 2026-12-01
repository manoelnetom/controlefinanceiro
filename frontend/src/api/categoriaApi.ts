import type { Categoria, CategoriaAlteracao, CategoriaCriacao, TipoMovimentacao } from '../types/categoria'
import { http } from './http'

const RECURSO = '/api/categorias'

export const categoriaApi = {
  async listar(tipo?: TipoMovimentacao): Promise<Categoria[]> {
    const resposta = await http.get<Categoria[]>(RECURSO, { params: tipo ? { tipo } : undefined })
    return resposta.data
  },

  async buscarPorId(id: number): Promise<Categoria> {
    const resposta = await http.get<Categoria>(`${RECURSO}/${id}`)
    return resposta.data
  },

  async criar(dados: CategoriaCriacao): Promise<Categoria> {
    const resposta = await http.post<Categoria>(RECURSO, dados)
    return resposta.data
  },

  async alterar(id: number, dados: CategoriaAlteracao): Promise<Categoria> {
    const resposta = await http.put<Categoria>(`${RECURSO}/${id}`, dados)
    return resposta.data
  },

  async excluir(id: number): Promise<void> {
    await http.delete(`${RECURSO}/${id}`)
  },
}
