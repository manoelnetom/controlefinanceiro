import { MovimentacaoLista } from '../MovimentacaoLista'

/** Detalhamento paginado (50 por página) das movimentações do relatório (RF06). */
export function DetalhamentoRelatorio({ pagina, onMudarPagina }) {
  if (pagina.totalItens === 0) {
    return <p>Nenhuma movimentação no período.</p>
  }
  const atual = pagina.pagina + 1
  return (
    <div className="detalhamento">
      <p className="legenda-periodo">
        Página {atual} de {pagina.totalPaginas} · {pagina.totalItens}{' '}
        {pagina.totalItens === 1 ? 'movimentação' : 'movimentações'}
      </p>
      <MovimentacaoLista movimentacoes={pagina.itens} somenteLeitura />
      {pagina.totalPaginas > 1 && (
        <nav className="paginacao" aria-label="Paginação do detalhamento">
          <button
            type="button"
            className="botao-secundario"
            disabled={pagina.pagina === 0}
            onClick={() => onMudarPagina(pagina.pagina - 1)}
          >
            Anterior
          </button>
          <button
            type="button"
            className="botao-secundario"
            disabled={atual >= pagina.totalPaginas}
            onClick={() => onMudarPagina(pagina.pagina + 1)}
          >
            Próxima
          </button>
        </nav>
      )}
    </div>
  )
}
