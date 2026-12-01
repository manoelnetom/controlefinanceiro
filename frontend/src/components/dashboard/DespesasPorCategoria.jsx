import { Link } from 'react-router'
import { formatarMoeda, formatarPercentual, nomeDoMes } from '../../utils/formatadores'
import { periodoDoMes } from '../../utils/meses'

/**
 * Composição das despesas do mês (FR-007, FR-008). As barras trazem nome, valor e percentual em
 * texto (alternativa acessível — FR-013); cada categoria leva às Movimentações filtradas.
 */
export function DespesasPorCategoria({ mes, composicao }) {
  if (composicao.categorias.length === 0) {
    return <p>Nenhuma despesa em {nomeDoMes(mes)}.</p>
  }
  const { dataInicio, dataFim } = periodoDoMes(mes)

  return (
    <ul className="composicao" aria-label={`Despesas por categoria em ${nomeDoMes(mes)}`}>
      {composicao.categorias.map((categoria) => (
        <li key={categoria.categoriaId ?? 'outras'} className="item-composicao">
          <span className="linha-composicao">
            <span className="nome-composicao">
              {categoria.categoriaId == null ? (
                `${categoria.nome} (${categoria.quantidadeAgrupada} ${categoria.quantidadeAgrupada === 1 ? 'categoria' : 'categorias'})`
              ) : (
                <Link
                  to={`/movimentacoes?categoriaId=${categoria.categoriaId}&dataInicio=${dataInicio}&dataFim=${dataFim}`}
                >
                  {categoria.nome}
                </Link>
              )}
            </span>
            <span className="valor-composicao">
              {formatarMoeda(categoria.valor)} · {formatarPercentual(categoria.percentual)}
            </span>
          </span>
          <span className="trilho-barra" aria-hidden="true">
            <span className="barra-composicao" style={{ width: `${categoria.percentual}%` }} />
          </span>
        </li>
      ))}
    </ul>
  )
}
