import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { CategoriasRelatorio } from '../components/relatorios/CategoriasRelatorio'
import { CATEGORIAS } from './dadosRelatorio'

describe('CategoriasRelatorio (US2)', () => {
  it('mostra barras e tabela com valor, quantidade e percentual', () => {
    render(<CategoriasRelatorio categorias={CATEGORIAS} tipo="" onSelecionarCategoria={() => {}} />)

    const despesas = screen.getByRole('table', { name: 'Tabela de despesas' })
    const moradia = within(despesas).getByRole('button', { name: 'Moradia' }).closest('tr')
    expect(moradia).toHaveTextContent('R$ 1.200,00')
    expect(moradia).toHaveTextContent('1')
    expect(moradia).toHaveTextContent('77,4%')
    expect(screen.getByRole('img', { name: /Despesas: Moradia R\$ 1\.200,00 \(77,4%\)/ })).toBeInTheDocument()
    const receitas = screen.getByRole('table', { name: 'Tabela de receitas' })
    expect(within(receitas).getAllByRole('row')).toHaveLength(3)
  })

  it('seções vazias têm mensagem própria', () => {
    render(
      <CategoriasRelatorio
        categorias={{ ...CATEGORIAS, receitas: [], despesas: [] }}
        tipo=""
        onSelecionarCategoria={() => {}}
      />,
    )
    expect(screen.getByText('Nenhuma despesa no período.')).toBeInTheDocument()
    expect(screen.getByText('Nenhuma receita no período.')).toBeInTheDocument()
  })

  it('escolher uma categoria pede o detalhamento filtrado (FR-010)', async () => {
    const onSelecionarCategoria = vi.fn()
    render(<CategoriasRelatorio categorias={CATEGORIAS} tipo="" onSelecionarCategoria={onSelecionarCategoria} />)
    await userEvent.click(screen.getByRole('button', { name: 'Alimentação' }))
    expect(onSelecionarCategoria).toHaveBeenCalledWith(4)
  })

  it('com filtro de tipo mostra só a seção do tipo', () => {
    render(<CategoriasRelatorio categorias={CATEGORIAS} tipo="DESPESA" onSelecionarCategoria={() => {}} />)
    expect(screen.queryByRole('table', { name: 'Tabela de receitas' })).not.toBeInTheDocument()
    expect(screen.getByRole('table', { name: 'Tabela de despesas' })).toBeInTheDocument()
  })
})
