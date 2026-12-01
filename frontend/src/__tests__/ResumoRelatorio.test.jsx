import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { ResumoRelatorio } from '../components/relatorios/ResumoRelatorio'
import { RESUMO } from './dadosRelatorio'

describe('ResumoRelatorio (US1)', () => {
  it('mostra os cinco indicadores e destaca saldo negativo', () => {
    render(
      <ResumoRelatorio
        resumo={{ ...RESUMO, totalReceitas: 800.5, saldo: -750.25, quantidadeReceitas: 1, quantidadeDespesas: 2 }}
      />,
    )
    expect(screen.getByText('R$ 800,50')).toBeInTheDocument()
    expect(screen.getByText('R$ 1.550,75')).toBeInTheDocument()
    expect(screen.getByText('-R$ 750,25')).toBeInTheDocument()
    expect(screen.getByText('Saldo negativo')).toBeInTheDocument()
    expect(screen.getByText('Quantidade de receitas').nextSibling).toHaveTextContent('1')
    expect(screen.getByText('Quantidade de despesas').nextSibling).toHaveTextContent('2')
  })

  it('período vazio mostra zeros e mensagem', () => {
    render(
      <ResumoRelatorio
        resumo={{
          ...RESUMO,
          totalReceitas: 0,
          totalDespesas: 0,
          saldo: 0,
          quantidadeReceitas: 0,
          quantidadeDespesas: 0,
        }}
      />,
    )
    expect(screen.getAllByText('R$ 0,00')).toHaveLength(3)
    expect(screen.getByText('Nenhuma movimentação no período.')).toBeInTheDocument()
  })

  it('com filtro de tipo esconde os cartões do outro tipo', () => {
    render(<ResumoRelatorio resumo={{ ...RESUMO, tipo: 'DESPESA', totalReceitas: 0, quantidadeReceitas: 0 }} />)
    expect(screen.queryByText('Receitas')).not.toBeInTheDocument()
    expect(screen.queryByText('Quantidade de receitas')).not.toBeInTheDocument()
    expect(screen.getByText('Despesas')).toBeInTheDocument()
  })
})
