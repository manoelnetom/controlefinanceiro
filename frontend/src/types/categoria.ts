/** Mesmo vocabulário do enum TipoMovimentacao do backend. */
export type TipoMovimentacao = 'RECEITA' | 'DESPESA'

export const TIPOS_MOVIMENTACAO: TipoMovimentacao[] = ['RECEITA', 'DESPESA']

export const ROTULO_TIPO: Record<TipoMovimentacao, string> = {
  RECEITA: 'Receita',
  DESPESA: 'Despesa',
}

export interface Categoria {
  id: number
  nome: string
  tipo: TipoMovimentacao
  descricao: string | null
}

export interface CategoriaCriacao {
  nome: string
  tipo: TipoMovimentacao
  descricao: string | null
}

/** O tipo nunca é enviado na alteração: ele é imutável (FR-012). */
export interface CategoriaAlteracao {
  nome: string
  descricao: string | null
}
