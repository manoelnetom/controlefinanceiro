import { Link } from 'react-router'
import { ROTULO_TIPO } from '../constants/tipoMovimentacao'
import { formatarData, valorComSinal } from '../utils/formatadores'

/** `somenteLeitura` oculta as ações (usado no dashboard — 003). */
export function MovimentacaoLista({ movimentacoes, voltarPara = '', onExcluir, somenteLeitura = false }) {
  return (
    <ul className="lista-categorias" aria-label="Movimentações">
      {movimentacoes.map((movimentacao) => (
        <li key={movimentacao.id} className="item-movimentacao">
          <span className="detalhes">{formatarData(movimentacao.data)}</span>
          <span className="linha">
            <span className="descricao">{movimentacao.descricao}</span>
            <span className="detalhes">{movimentacao.categoriaNome}</span>
          </span>
          <span className="linha">
            <span className={`badge badge-${movimentacao.tipo.toLowerCase()}`}>{ROTULO_TIPO[movimentacao.tipo]}</span>
            <span className={movimentacao.tipo === 'RECEITA' ? 'valor-receita' : 'valor-despesa'}>
              {valorComSinal(movimentacao)}
            </span>
          </span>
          {!somenteLeitura && (
            <span className="acoes">
              <Link
                to={`/movimentacoes/${movimentacao.id}/editar`}
                state={{ voltarPara }}
                className="botao botao-secundario"
                aria-label={`Editar ${movimentacao.descricao}`}
              >
                Editar
              </Link>
              {onExcluir && (
                <button
                  type="button"
                  className="botao-perigo"
                  onClick={() => onExcluir(movimentacao)}
                  aria-label={`Excluir ${movimentacao.descricao}`}
                >
                  Excluir
                </button>
              )}
            </span>
          )}
        </li>
      ))}
    </ul>
  )
}
