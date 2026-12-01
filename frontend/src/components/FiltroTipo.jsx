import { useId } from 'react'

const OPCOES = [
  { valor: undefined, rotulo: 'Todas' },
  { valor: 'RECEITA', rotulo: 'Receitas' },
  { valor: 'DESPESA', rotulo: 'Despesas' },
]

export function FiltroTipo({ value, onChange }) {
  const nome = useId()
  return (
    <fieldset className="filtro">
      <legend>Filtrar por tipo</legend>
      {OPCOES.map((opcao) => (
        <label key={opcao.rotulo}>
          <input type="radio" name={nome} checked={value === opcao.valor} onChange={() => onChange(opcao.valor)} />
          {opcao.rotulo}
        </label>
      ))}
    </fieldset>
  )
}
