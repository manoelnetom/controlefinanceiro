import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { describe, expect, it } from 'vitest'
import { DespesasPorCategoria } from '../components/dashboard/DespesasPorCategoria'

function renderizar(composicao) {
  render(
    <MemoryRouter>
      <DespesasPorCategoria mes="2026-11" composicao={composicao} />
    </MemoryRouter>,
  )
}

describe('DespesasPorCategoria', () => {
  it('mostra as categorias em ordem com valor e percentual, com links para Movimentações', () => {
    renderizar({
      mes: '2026-11',
      totalDespesas: 1550.75,
      categorias: [
        { categoriaId: 4, nome: 'Moradia', valor: 1200, percentual: 77.4, quantidadeAgrupada: 1 },
        { categoriaId: 2, nome: 'Alimentação', valor: 350.75, percentual: 22.6, quantidadeAgrupada: 1 },
      ],
    })
    const itens = screen.getAllByRole('listitem')
    expect(itens[0]).toHaveTextContent('Moradia')
    expect(itens[0]).toHaveTextContent('R$ 1.200,00')
    expect(itens[0]).toHaveTextContent('77,4%')
    expect(itens[1]).toHaveTextContent('22,6%')
    expect(screen.getByRole('link', { name: 'Moradia' })).toHaveAttribute(
      'href',
      '/movimentacoes?categoriaId=4&dataInicio=2026-11-01&dataFim=2026-11-30',
    )
  })

  it('"Outras" aparece sem link e com a quantidade de categorias', () => {
    renderizar({
      mes: '2026-11',
      totalDespesas: 100,
      categorias: [{ categoriaId: null, nome: 'Outras', valor: 100, percentual: 100, quantidadeAgrupada: 2 }],
    })
    expect(screen.getByText('Outras (2 categorias)')).toBeInTheDocument()
    expect(screen.queryByRole('link')).not.toBeInTheDocument()
  })

  it('mês sem despesas mostra mensagem', () => {
    renderizar({ mes: '2026-11', totalDespesas: 0, categorias: [] })
    expect(screen.getByText('Nenhuma despesa em novembro de 2026.')).toBeInTheDocument()
  })
})
