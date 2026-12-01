import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { categoriaApi } from '../api/categoriaApi'
import { CategoriasPage } from '../pages/CategoriasPage'
import type { Categoria } from '../types/categoria'
import { erroDaApi } from './utilitarios'

vi.mock('../api/categoriaApi', () => ({
  categoriaApi: {
    listar: vi.fn(),
    excluir: vi.fn(),
  },
}))

const CATEGORIAS: Categoria[] = [
  { id: 1, nome: 'Alimentação', tipo: 'DESPESA', descricao: 'Mercado' },
  { id: 2, nome: 'Salário', tipo: 'RECEITA', descricao: null },
]

function MostrarBusca() {
  return <output data-testid="busca">{useLocation().search}</output>
}

function renderizar(entrada = '/categorias') {
  render(
    <MemoryRouter initialEntries={[entrada]}>
      <Routes>
        <Route
          path="/categorias"
          element={
            <>
              <CategoriasPage />
              <MostrarBusca />
            </>
          }
        />
      </Routes>
    </MemoryRouter>,
  )
}

describe('CategoriasPage — consulta e filtro', () => {
  beforeEach(() => {
    vi.mocked(categoriaApi.listar).mockReset()
  })

  it('exibe as categorias retornadas pela API', async () => {
    vi.mocked(categoriaApi.listar).mockResolvedValue(CATEGORIAS)
    renderizar()

    const lista = await screen.findByRole('list', { name: 'Categorias' })
    const itens = within(lista).getAllByRole('listitem')
    expect(itens).toHaveLength(2)
    expect(within(itens[0]).getByText('Alimentação')).toBeInTheDocument()
    expect(within(itens[0]).getByText('Despesa')).toBeInTheDocument()
    expect(within(itens[0]).getByText('Mercado')).toBeInTheDocument()
    expect(within(itens[1]).getByText('Receita')).toBeInTheDocument()
    expect(categoriaApi.listar).toHaveBeenCalledWith(undefined)
  })

  it('mostra mensagem quando não há categorias', async () => {
    vi.mocked(categoriaApi.listar).mockResolvedValue([])
    renderizar()

    expect(await screen.findByText('Nenhuma categoria cadastrada.')).toBeInTheDocument()
  })

  it('filtra por tipo e reflete o filtro na URL', async () => {
    vi.mocked(categoriaApi.listar).mockResolvedValue(CATEGORIAS)
    renderizar()
    await screen.findByRole('list', { name: 'Categorias' })

    await userEvent.click(screen.getByLabelText('Receitas'))

    expect(categoriaApi.listar).toHaveBeenLastCalledWith('RECEITA')
    expect(screen.getByTestId('busca')).toHaveTextContent('?tipo=RECEITA')
  })

  it('aplica o filtro presente na URL ao carregar', async () => {
    vi.mocked(categoriaApi.listar).mockResolvedValue([])
    renderizar('/categorias?tipo=DESPESA')

    await screen.findByText('Nenhuma categoria cadastrada.')
    expect(categoriaApi.listar).toHaveBeenCalledWith('DESPESA')
    expect(screen.getByLabelText('Despesas')).toBeChecked()
  })

  it('mostra mensagem de erro quando a requisição falha', async () => {
    vi.mocked(categoriaApi.listar).mockRejectedValue(
      erroDaApi({ status: 500, title: 'Erro interno', detail: 'Ocorreu um erro inesperado.', codigo: 'ERRO_INTERNO' }),
    )
    renderizar()

    expect(await screen.findByRole('alert')).toHaveTextContent('Ocorreu um erro inesperado.')
  })
})
