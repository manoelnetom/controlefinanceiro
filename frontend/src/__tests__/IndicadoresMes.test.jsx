import { render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { describe, expect, it } from 'vitest'
import { IndicadoresMes } from '../components/dashboard/IndicadoresMes'

const NOVEMBRO = {
  mes: '2026-11',
  receitas: { atual: 5800.5, anterior: 5000, variacaoPercentual: 16.0, tendencia: 'ALTA', favoravel: true },
  despesas: { atual: 1550.75, anterior: 1240.6, variacaoPercentual: 25.0, tendencia: 'ALTA', favoravel: false },
  saldo: { atual: 4249.75, anterior: 3759.4, diferenca: 490.35, tendencia: 'ALTA', favoravel: true },
}

function renderizar(indicadores, props = {}) {
  render(
    <MemoryRouter>
      <IndicadoresMes mes="2026-11" indicadores={indicadores} {...props} />
    </MemoryRouter>,
  )
}

function cartao(rotulo) {
  return screen.getByText(rotulo, { selector: '.rotulo' }).closest('.cartao-resumo')
}

describe('IndicadoresMes', () => {
  it('mostra os três indicadores em reais', () => {
    renderizar(NOVEMBRO)
    expect(within(cartao('Receitas')).getByText('R$ 5.800,50')).toBeInTheDocument()
    expect(within(cartao('Despesas')).getByText('R$ 1.550,75')).toBeInTheDocument()
    expect(within(cartao('Saldo')).getByText('R$ 4.249,75')).toBeInTheDocument()
  })

  it('mostra a variação com seta, sinal e rótulo de favorável/desfavorável', () => {
    renderizar(NOVEMBRO)
    expect(within(cartao('Receitas')).getByText('▲ +16,0%')).toBeInTheDocument()
    expect(within(cartao('Receitas')).getByText('favorável')).toBeInTheDocument()
    expect(within(cartao('Despesas')).getByText('▲ +25,0%')).toBeInTheDocument()
    expect(within(cartao('Despesas')).getByText('desfavorável')).toBeInTheDocument()
    expect(within(cartao('Saldo')).getByText('▲ +R$ 490,35')).toBeInTheDocument()
    expect(within(cartao('Receitas')).getByText(/em relação a outubro de 2026/)).toBeInTheDocument()
  })

  it('indica quando não há base de comparação', () => {
    renderizar({
      ...NOVEMBRO,
      despesas: { atual: 100, anterior: 0, variacaoPercentual: null, tendencia: 'ALTA', favoravel: false },
    })
    expect(within(cartao('Despesas')).getByText('sem base de comparação')).toBeInTheDocument()
  })

  it('destaca saldo negativo com sinal, classe e texto', () => {
    renderizar({
      ...NOVEMBRO,
      saldo: { atual: -120, anterior: 50, diferenca: -170, tendencia: 'BAIXA', favoravel: false },
    })
    expect(within(cartao('Saldo')).getByText('-R$ 120,00')).toBeInTheDocument()
    expect(cartao('Saldo')).toHaveClass('saldo-negativo')
    expect(within(cartao('Saldo')).getByText('Saldo negativo')).toBeInTheDocument()
    expect(within(cartao('Saldo')).getByText('▼ -R$ 170,00')).toBeInTheDocument()
  })

  it('mês sem movimentações mostra zeros e convite para registrar', () => {
    const zero = { atual: 0, anterior: 0, variacaoPercentual: null, tendencia: 'ESTAVEL', favoravel: null }
    renderizar({ mes: '2026-11', receitas: zero, despesas: zero, saldo: { ...zero, diferenca: 0 } })
    expect(screen.getAllByText('R$ 0,00').length).toBeGreaterThanOrEqual(3)
    expect(screen.getByText('Nenhuma movimentação em novembro de 2026.')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Registrar movimentação' })).toHaveAttribute('href', '/movimentacoes/nova')
  })

  it('mostra o erro do bloco', () => {
    renderizar(null, { erro: 'Não foi possível conectar ao servidor.' })
    expect(screen.getByRole('alert')).toHaveTextContent('Não foi possível conectar ao servidor.')
  })

  it('exibe o valor máximo suportado sem truncar (caso de borda)', () => {
    const maximo = { atual: 9999999999999.99, anterior: 0, variacaoPercentual: null, tendencia: 'ALTA', favoravel: true }
    renderizar({ ...NOVEMBRO, receitas: maximo, saldo: { ...NOVEMBRO.saldo, atual: 9999999999999.99 } })
    expect(within(cartao('Receitas')).getByText('R$ 9.999.999.999.999,99')).toBeInTheDocument()
    expect(within(cartao('Saldo')).getByText('R$ 9.999.999.999.999,99')).toBeInTheDocument()
  })
})

