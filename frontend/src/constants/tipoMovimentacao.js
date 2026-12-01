/**
 * Tipos de movimentação — mesmo vocabulário do enum TipoMovimentacao do backend.
 *
 * Formato de uma categoria retornada pela API (ver contracts da 001):
 * { id: number, nome: string, tipo: 'RECEITA' | 'DESPESA', descricao: string | null }
 */
export const TIPOS_MOVIMENTACAO = ['RECEITA', 'DESPESA']

export const ROTULO_TIPO = {
  RECEITA: 'Receita',
  DESPESA: 'Despesa',
}
