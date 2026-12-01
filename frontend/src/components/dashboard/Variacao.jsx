import { formatarDiferenca, formatarPercentual, nomeDoMes } from '../../utils/formatadores'

const SETAS = { ALTA: '▲', BAIXA: '▼', ESTAVEL: '=' }

/**
 * Comparação com o mês anterior (FR-002, FR-003, FR-012): seta + valor com sinal + rótulo
 * favorável/desfavorável — nunca apenas cor. Para o saldo, recebe `diferenca` em reais.
 */
export function Variacao({ percentual, diferenca, tendencia, favoravel, mesAnterior }) {
  const ehSaldo = diferenca !== undefined
  if (!ehSaldo && percentual === null) {
    return <p className="variacao">sem base de comparação</p>
  }

  const valor = ehSaldo
    ? formatarDiferenca(diferenca)
    : `${percentual > 0 ? '+' : ''}${formatarPercentual(percentual)}`
  const classe = favoravel === true ? 'variacao-favoravel' : favoravel === false ? 'variacao-desfavoravel' : ''

  return (
    <p className={`variacao ${classe}`}>
      <span className="indicador-tendencia">{`${SETAS[tendencia]} ${valor}`}</span>{' '}
      {favoravel !== null && <span className="rotulo-variacao">{favoravel ? 'favorável' : 'desfavorável'}</span>}{' '}
      <span>em relação a {nomeDoMes(mesAnterior)}</span>
    </p>
  )
}
