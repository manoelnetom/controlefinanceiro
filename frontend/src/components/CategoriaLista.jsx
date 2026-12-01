import { Link } from 'react-router'
import { ROTULO_TIPO } from '../constants/tipoMovimentacao'

export function CategoriaLista({ categorias, onExcluir }) {
  return (
    <ul className="lista-categorias" aria-label="Categorias">
      {categorias.map((categoria) => (
        <li key={categoria.id} className="item-categoria">
          <span className="nome">{categoria.nome}</span>
          <span>
            <span className={`badge badge-${categoria.tipo.toLowerCase()}`}>{ROTULO_TIPO[categoria.tipo]}</span>
          </span>
          <span className="descricao">{categoria.descricao ?? ''}</span>
          <span className="acoes">
            <Link
              to={`/categorias/${categoria.id}/editar`}
              className="botao botao-secundario"
              aria-label={`Editar ${categoria.nome}`}
            >
              Editar
            </Link>
            {onExcluir && (
              <button
                type="button"
                className="botao-perigo"
                onClick={() => onExcluir(categoria)}
                aria-label={`Excluir ${categoria.nome}`}
              >
                Excluir
              </button>
            )}
          </span>
        </li>
      ))}
    </ul>
  )
}
