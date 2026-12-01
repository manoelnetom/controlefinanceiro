import { useId } from 'react'

/**
 * Filtros da listagem (FR-010): período, tipo e categoria. Com um tipo selecionado,
 * a lista de categorias mostra apenas as daquele tipo.
 */
export function FiltrosMovimentacao({ filtros, categorias, onChange, onTodoPeriodo, onLimpar }) {
  const id = useId()
  const categoriasDoTipo = filtros.tipo ? categorias.filter((categoria) => categoria.tipo === filtros.tipo) : categorias

  function alterarTipo(tipo) {
    const categoriaAtual = categorias.find((categoria) => String(categoria.id) === filtros.categoriaId)
    const categoriaCompativel = !tipo || !categoriaAtual || categoriaAtual.tipo === tipo
    onChange({ tipo, categoriaId: categoriaCompativel ? filtros.categoriaId : '' })
  }

  return (
    <div className="filtros" role="search" aria-label="Filtros de movimentações">
      <div className="campo">
        <label htmlFor={`${id}-inicio`}>De</label>
        <input
          id={`${id}-inicio`}
          type="date"
          value={filtros.dataInicio}
          onChange={(e) => onChange({ dataInicio: e.target.value })}
        />
      </div>
      <div className="campo">
        <label htmlFor={`${id}-fim`}>Até</label>
        <input
          id={`${id}-fim`}
          type="date"
          value={filtros.dataFim}
          onChange={(e) => onChange({ dataFim: e.target.value })}
        />
      </div>
      <div className="campo">
        <label htmlFor={`${id}-tipo`}>Tipo</label>
        <select id={`${id}-tipo`} value={filtros.tipo} onChange={(e) => alterarTipo(e.target.value)}>
          <option value="">Todos</option>
          <option value="RECEITA">Receitas</option>
          <option value="DESPESA">Despesas</option>
        </select>
      </div>
      <div className="campo">
        <label htmlFor={`${id}-categoria`}>Categoria</label>
        <select
          id={`${id}-categoria`}
          value={filtros.categoriaId}
          onChange={(e) => onChange({ categoriaId: e.target.value })}
        >
          <option value="">Todas</option>
          {categoriasDoTipo.map((categoria) => (
            <option key={categoria.id} value={String(categoria.id)}>
              {categoria.nome}
            </option>
          ))}
        </select>
      </div>
      <button type="button" className="botao-secundario" onClick={onTodoPeriodo}>
        Todo o período
      </button>
      <button type="button" className="botao-secundario" onClick={onLimpar}>
        Limpar filtros
      </button>
    </div>
  )
}
