import { Link } from 'react-router'
import { periodoDoMes } from '../../utils/meses'
import { MovimentacaoLista } from '../MovimentacaoLista'

/** As 5 movimentações mais recentes do mês, somente leitura, com acesso à lista completa (FR-009). */
export function UltimasMovimentacoes({ mes, movimentacoes }) {
  const { dataInicio, dataFim } = periodoDoMes(mes)
  return (
    <>
      {movimentacoes.length === 0 ? (
        <p>Nenhuma movimentação neste mês.</p>
      ) : (
        <MovimentacaoLista movimentacoes={movimentacoes} somenteLeitura />
      )}
      <p>
        <Link to={`/movimentacoes?dataInicio=${dataInicio}&dataFim=${dataFim}`}>Ver todas</Link>
      </p>
    </>
  )
}
