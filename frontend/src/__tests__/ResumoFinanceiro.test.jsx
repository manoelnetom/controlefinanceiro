import { render, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { ResumoFinanceiro } from '../components/ResumoFinanceiro'

function cartao(rotulo) {
  return screen.getByText(rotulo, { selector: '.rotulo' }).closest('.cartao-resumo')
}

describe('ResumoFinanceiro', () => {
  it('mostra receitas, despesas e saldo em reais com a legenda do período', () => {
    render(
      <ResumoFinanceiro
        resumo={{ dataInicio: '2026-11-01', dataFim: '2026-11-30', totalReceitas: 5800.5, totalDespesas: 1550.75, saldo: 4249.75 }}
      />,
    )

    expect(screen.getByText('01/11/2026 a 30/11/2026')).toBeInTheDocument()
    expect(within(cartao('Receitas')).getByText('R$ 5.800,50')).toBeInTheDocument()
    expect(within(cartao('Despesas')).getByText('R$ 1.550,75')).toBeInTheDocument()
    expect(within(cartao('Saldo')).getByText('R$ 4.249,75')).toBeInTheDocument()
    expect(cartao('Saldo')).toHaveClass('saldo-positivo')
  })

  it('destaca saldo negativo com sinal, classe e texto (não só cor)', () => {
    render(<ResumoFinanceiro resumo={{ dataInicio: null, dataFim: null, totalReceitas: 100, totalDespesas: 220, saldo: -120 }} />)

    expect(screen.getByText('Todo o período')).toBeInTheDocument()
    expect(within(cartao('Saldo')).getByText('-R$ 120,00')).toBeInTheDocument()
    expect(cartao('Saldo')).toHaveClass('saldo-negativo')
    expect(within(cartao('Saldo')).getByText('Saldo negativo')).toBeInTheDocument()
  })

  it('descreve períodos abertos', () => {
    const { rerender } = render(
      <ResumoFinanceiro resumo={{ dataInicio: '2026-11-01', dataFim: null, totalReceitas: 0, totalDespesas: 0, saldo: 0 }} />,
    )
    expect(screen.getByText('A partir de 01/11/2026')).toBeInTheDocument()

    rerender(<ResumoFinanceiro resumo={{ dataInicio: null, dataFim: '2026-11-30', totalReceitas: 0, totalDespesas: 0, saldo: 0 }} />)
    expect(screen.getByText('Até 30/11/2026')).toBeInTheDocument()
  })

  it('mostra o erro quando o resumo não pôde ser carregado', () => {
    render(<ResumoFinanceiro erro="Não foi possível conectar ao servidor." />)
    expect(screen.getByRole('alert')).toHaveTextContent('Não foi possível conectar ao servidor.')
  })
})
