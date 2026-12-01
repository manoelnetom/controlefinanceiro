import { render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { describe, expect, it } from 'vitest'
import { UltimasMovimentacoes } from '../components/dashboard/UltimasMovimentacoes'

function renderizar(movimentacoes) {
  render(
    <MemoryRouter>
      <UltimasMovimentacoes mes="2026-11" movimentacoes={movimentacoes} />
    </MemoryRouter>,
  )
}

describe('UltimasMovimentacoes', () => {
  it('lista somente leitura com valores e sinal, e link para todas do mês', () => {
    renderizar([
      { id: 2, descricao: 'Supermercado', valor: 350.75, data: '2026-11-10', tipo: 'DESPESA', categoriaId: 2, categoriaNome: 'Alimentação' },
      { id: 1, descricao: 'Salário', valor: 5000, data: '2026-11-05', tipo: 'RECEITA', categoriaId: 1, categoriaNome: 'Salário' },
    ])
    const lista = screen.getByRole('list', { name: 'Movimentações' })
    expect(within(lista).getAllByRole('listitem')).toHaveLength(2)
    expect(within(lista).getByText('10/11/2026')).toBeInTheDocument()
    expect(within(lista).getByText('- R$ 350,75')).toBeInTheDocument()
    expect(within(lista).getByText('+ R$ 5.000,00')).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: /Editar/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Excluir/ })).not.toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Ver todas' })).toHaveAttribute(
      'href',
      '/movimentacoes?dataInicio=2026-11-01&dataFim=2026-11-30',
    )
  })

  it('mês sem movimentações mostra mensagem', () => {
    renderizar([])
    expect(screen.getByText('Nenhuma movimentação neste mês.')).toBeInTheDocument()
  })
})
