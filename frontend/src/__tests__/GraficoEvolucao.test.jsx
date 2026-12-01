import { render, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { GraficoEvolucao } from '../components/dashboard/GraficoEvolucao'

const EVOLUCAO = {
  mesFinal: '2026-11',
  meses: [
    { mes: '2026-06', receitas: 4000, despesas: 0, saldo: 4000 },
    { mes: '2026-07', receitas: 0, despesas: 0, saldo: 0 },
    { mes: '2026-08', receitas: 0, despesas: 0, saldo: 0 },
    { mes: '2026-09', receitas: 0, despesas: 900, saldo: -900 },
    { mes: '2026-10', receitas: 5000, despesas: 1240.6, saldo: 3759.4 },
    { mes: '2026-11', receitas: 5800.5, despesas: 1550.75, saldo: 4249.75 },
  ],
}

describe('GraficoEvolucao', () => {
  it('desenha o gráfico com descrição acessível e legenda em texto', () => {
    render(<GraficoEvolucao evolucao={EVOLUCAO} />)
    expect(screen.getByRole('img', { name: 'Evolução de junho a novembro de 2026' })).toBeInTheDocument()
    expect(screen.getByText('Receitas', { selector: '.legenda-grafico *' })).toBeInTheDocument()
    expect(screen.getByText('Despesas', { selector: '.legenda-grafico *' })).toBeInTheDocument()
  })

  it('oferece uma tabela com os mesmos valores', () => {
    render(<GraficoEvolucao evolucao={EVOLUCAO} />)
    const tabela = screen.getByRole('table', { name: 'Evolução mensal' })
    const linhas = within(tabela).getAllByRole('row')
    expect(linhas).toHaveLength(7)
    expect(within(linhas[6]).getByText('nov/2026')).toBeInTheDocument()
    expect(within(linhas[6]).getByText('R$ 5.800,50')).toBeInTheDocument()
    expect(within(linhas[6]).getByText('R$ 1.550,75')).toBeInTheDocument()
    expect(within(linhas[6]).getByText('R$ 4.249,75')).toBeInTheDocument()
    expect(within(linhas[4]).getByText('-R$ 900,00')).toBeInTheDocument()
  })

  it('descreve janelas que atravessam o ano', () => {
    render(
      <GraficoEvolucao
        evolucao={{
          mesFinal: '2026-03',
          meses: ['2025-10', '2025-11', '2025-12', '2026-01', '2026-02', '2026-03'].map((mes) => ({
            mes,
            receitas: 0,
            despesas: 0,
            saldo: 0,
          })),
        }}
      />,
    )
    expect(screen.getByRole('img', { name: 'Evolução de outubro de 2025 a março de 2026' })).toBeInTheDocument()
  })
})
