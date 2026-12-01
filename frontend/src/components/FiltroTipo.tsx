import { useId } from 'react'
import type { TipoMovimentacao } from '../types/categoria'

const OPCOES: { valor: TipoMovimentacao | undefined; rotulo: string }[] = [
  { valor: undefined, rotulo: 'Todas' },
  { valor: 'RECEITA', rotulo: 'Receitas' },
  { valor: 'DESPESA', rotulo: 'Despesas' },
]

interface FiltroTipoProps {
  value: TipoMovimentacao | undefined
  onChange: (tipo: TipoMovimentacao | undefined) => void
}

export function FiltroTipo({ value, onChange }: FiltroTipoProps) {
  const nome = useId()
  return (
    <fieldset className="filtro">
      <legend>Filtrar por tipo</legend>
      {OPCOES.map((opcao) => (
        <label key={opcao.rotulo}>
          <input
            type="radio"
            name={nome}
            checked={value === opcao.valor}
            onChange={() => onChange(opcao.valor)}
          />
          {opcao.rotulo}
        </label>
      ))}
    </fieldset>
  )
}
