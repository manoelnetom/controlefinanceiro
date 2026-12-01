import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { describe, expect, it, vi } from 'vitest'
import { DetalhamentoRelatorio } from '../components/relatorios/DetalhamentoRelatorio'
import { pagina } from './dadosRelatorio'

function renderizar(dados, onMudarPagina = vi.fn()) {
  render(
    <MemoryRouter>
      <DetalhamentoRelatorio pagina={dados} onMudarPagina={onMudarPagina} />
    </MemoryRouter>,
  )
  return onMudarPagina
}

describe('DetalhamentoRelatorio (US4)', () => {
  it('lista somente leitura com total e navegação', async () => {
    const onMudarPagina = renderizar(pagina({ pagina: 1, totalItens: 120, totalPaginas: 3 }))

    expect(screen.getByText('Página 2 de 3 · 120 movimentações')).toBeInTheDocument()
    expect(screen.getByText('Supermercado')).toBeInTheDocument()
    expect(screen.getByText('- R$ 200,75')).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: /Editar/ })).not.toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Próxima' }))
    expect(onMudarPagina).toHaveBeenLastCalledWith(2)
    await userEvent.click(screen.getByRole('button', { name: 'Anterior' }))
    expect(onMudarPagina).toHaveBeenLastCalledWith(0)
  })

  it('primeira e última página desabilitam os botões', () => {
    renderizar(pagina({ pagina: 0, totalItens: 120, totalPaginas: 3 }))
    expect(screen.getByRole('button', { name: 'Anterior' })).toBeDisabled()
  })

  it('página única não mostra paginação; vazio mostra mensagem', () => {
    renderizar(pagina())
    expect(screen.queryByRole('navigation', { name: /Paginação/ })).not.toBeInTheDocument()
  })

  it('período vazio', () => {
    renderizar({ itens: [], pagina: 0, tamanhoPagina: 50, totalItens: 0, totalPaginas: 0 })
    expect(screen.getByText('Nenhuma movimentação no período.')).toBeInTheDocument()
  })
})
