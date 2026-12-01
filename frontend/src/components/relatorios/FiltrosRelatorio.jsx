import { categoriaApi } from '../../api/categoriaApi'
import { useBlocoDoDashboard } from '../../hooks/useBlocoDoDashboard'
import { AtalhosPeriodo } from './AtalhosPeriodo'

/**
 * Filtros do relatório: período livre com atalhos, tipo e categoria (RF01, RF08). Cada mudança
 * chama `onChange` com os campos alterados; a página grava na URL e recarrega todas as seções.
 */
export function FiltrosRelatorio({ filtros, onChange }) {
  const { dados: categorias } = useBlocoDoDashboard(() => categoriaApi.listar(), 'categorias')
  const disponiveis = (categorias ?? []).filter((categoria) => !filtros.tipo || categoria.tipo === filtros.tipo)

  function mudarData(campo, valor) {
    if (valor) onChange({ [campo]: valor })
  }

  function mudarTipo(tipo) {
    const categoriaAtual = (categorias ?? []).find((categoria) => String(categoria.id) === filtros.categoriaId)
    const compativel = !tipo || !categoriaAtual || categoriaAtual.tipo === tipo
    onChange({ tipo, categoriaId: compativel ? filtros.categoriaId : '' })
  }

  return (
    <form className="filtros filtros-relatorio" aria-label="Filtros do relatório" onSubmit={(e) => e.preventDefault()}>
      <div className="campo">
        <label htmlFor="relatorio-de">De</label>
        <input
          id="relatorio-de"
          type="date"
          value={filtros.dataInicio}
          onChange={(e) => mudarData('dataInicio', e.target.value)}
        />
      </div>
      <div className="campo">
        <label htmlFor="relatorio-ate">Até</label>
        <input
          id="relatorio-ate"
          type="date"
          value={filtros.dataFim}
          onChange={(e) => mudarData('dataFim', e.target.value)}
        />
      </div>
      <div className="campo">
        <label htmlFor="relatorio-tipo">Tipo</label>
        <select id="relatorio-tipo" value={filtros.tipo} onChange={(e) => mudarTipo(e.target.value)}>
          <option value="">Todos</option>
          <option value="RECEITA">Receitas</option>
          <option value="DESPESA">Despesas</option>
        </select>
      </div>
      <div className="campo">
        <label htmlFor="relatorio-categoria">Categoria</label>
        <select
          id="relatorio-categoria"
          value={filtros.categoriaId}
          onChange={(e) => onChange({ categoriaId: e.target.value })}
        >
          <option value="">Todas</option>
          {disponiveis.map((categoria) => (
            <option key={categoria.id} value={String(categoria.id)}>
              {categoria.nome}
            </option>
          ))}
        </select>
      </div>
      <AtalhosPeriodo onEscolher={(periodo) => onChange(periodo)} />
    </form>
  )
}
