import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { categoriaApi } from '../api/categoriaApi'
import { CategoriasPage } from '../pages/CategoriasPage'
import { erroDaApi } from './utilitarios'

vi.mock('../api/categoriaApi', () => ({
  categoriaApi: {
    listar: vi.fn(),
    excluir: vi.fn(),
  },
}))

async function renderizarComDuasCategorias() {
  vi.mocked(categoriaApi.listar).mockResolvedValue([
    { id: 1, nome: 'Lazer', tipo: 'DESPESA', descricao: null },
    { id: 2, nome: 'Mercado', tipo: 'DESPESA', descricao: null },
  ])
  render(
    <MemoryRouter initialEntries={['/categorias']}>
      <CategoriasPage />
    </MemoryRouter>,
  )
  await screen.findByRole('list', { name: 'Categorias' })
}

describe('Exclusão de categoria', () => {
  beforeEach(() => {
    vi.mocked(categoriaApi.listar).mockReset()
    vi.mocked(categoriaApi.excluir).mockReset()
  })

  it('pede confirmação antes de excluir', async () => {
    await renderizarComDuasCategorias()

    await userEvent.click(screen.getByRole('button', { name: 'Excluir Lazer' }))

    const dialogo = screen.getByRole('dialog')
    expect(within(dialogo).getByText('Deseja excluir a categoria "Lazer"?')).toBeInTheDocument()
    expect(categoriaApi.excluir).not.toHaveBeenCalled()
  })

  it('cancelar mantém a categoria', async () => {
    await renderizarComDuasCategorias()

    await userEvent.click(screen.getByRole('button', { name: 'Excluir Lazer' }))
    await userEvent.click(screen.getByRole('button', { name: 'Cancelar' }))

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(categoriaApi.excluir).not.toHaveBeenCalled()
    expect(screen.getByText('Lazer')).toBeInTheDocument()
  })

  it('confirmar exclui, remove o item da lista e mostra sucesso', async () => {
    vi.mocked(categoriaApi.excluir).mockResolvedValue()
    await renderizarComDuasCategorias()

    await userEvent.click(screen.getByRole('button', { name: 'Excluir Lazer' }))
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar' }))

    expect(categoriaApi.excluir).toHaveBeenCalledWith(1)
    expect(await screen.findByText('Categoria excluída com sucesso.')).toBeInTheDocument()
    expect(screen.queryByText('Lazer')).not.toBeInTheDocument()
    expect(screen.getByText('Mercado')).toBeInTheDocument()
  })

  it('mostra a mensagem do backend quando a categoria está em uso (409)', async () => {
    vi.mocked(categoriaApi.excluir).mockRejectedValue(
      erroDaApi({
        status: 409,
        title: 'Categoria em uso',
        detail: 'A categoria "Mercado" possui movimentações associadas e não pode ser excluída.',
        codigo: 'CATEGORIA_EM_USO',
      }),
    )
    await renderizarComDuasCategorias()

    await userEvent.click(screen.getByRole('button', { name: 'Excluir Mercado' }))
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'A categoria "Mercado" possui movimentações associadas e não pode ser excluída.',
    )
    expect(screen.getByText('Mercado')).toBeInTheDocument()
  })
})
