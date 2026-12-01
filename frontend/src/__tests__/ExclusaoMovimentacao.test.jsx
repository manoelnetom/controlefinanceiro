import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { categoriaApi } from '../api/categoriaApi'
import { movimentacaoApi } from '../api/movimentacaoApi'
import { MovimentacoesPage } from '../pages/MovimentacoesPage'
import { erroDaApi } from './utilitarios'

vi.mock('../api/categoriaApi', () => ({ categoriaApi: { listar: vi.fn() } }))
vi.mock('../api/movimentacaoApi', () => ({
  movimentacaoApi: { listar: vi.fn(), resumo: vi.fn(), excluir: vi.fn() },
}))

const SUPERMERCADO = {
  id: 2,
  descricao: 'Supermercado',
  valor: 350.75,
  data: '2026-11-10',
  tipo: 'DESPESA',
  categoriaId: 2,
  categoriaNome: 'Alimentação',
}
const SALARIO = {
  id: 1,
  descricao: 'Salário de novembro',
  valor: 5000,
  data: '2026-11-05',
  tipo: 'RECEITA',
  categoriaId: 1,
  categoriaNome: 'Salário',
}

async function renderizar() {
  render(
    <MemoryRouter initialEntries={['/movimentacoes?dataInicio=2026-11-01&dataFim=2026-11-30']}>
      <MovimentacoesPage />
    </MemoryRouter>,
  )
  await screen.findByRole('list', { name: 'Movimentações' })
}

describe('Exclusão de movimentação', () => {
  beforeEach(() => {
    vi.mocked(categoriaApi.listar).mockResolvedValue([])
    vi.mocked(movimentacaoApi.listar).mockReset()
    vi.mocked(movimentacaoApi.listar).mockResolvedValue([SUPERMERCADO, SALARIO])
    vi.mocked(movimentacaoApi.resumo).mockReset()
    vi.mocked(movimentacaoApi.resumo).mockResolvedValue({
      dataInicio: '2026-11-01',
      dataFim: '2026-11-30',
      totalReceitas: 5000,
      totalDespesas: 350.75,
      saldo: 4649.25,
    })
    vi.mocked(movimentacaoApi.excluir).mockReset()
  })

  it('pede confirmação mostrando descrição e valor', async () => {
    await renderizar()

    await userEvent.click(screen.getByRole('button', { name: 'Excluir Supermercado' }))

    expect(
      within(screen.getByRole('dialog')).getByText('Deseja excluir a movimentação "Supermercado" de R$ 350,75?'),
    ).toBeInTheDocument()
    expect(movimentacaoApi.excluir).not.toHaveBeenCalled()
  })

  it('cancelar mantém a movimentação', async () => {
    await renderizar()

    await userEvent.click(screen.getByRole('button', { name: 'Excluir Supermercado' }))
    await userEvent.click(screen.getByRole('button', { name: 'Cancelar' }))

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(movimentacaoApi.excluir).not.toHaveBeenCalled()
  })

  it('confirmar exclui, recarrega lista e resumo e mostra sucesso', async () => {
    vi.mocked(movimentacaoApi.excluir).mockResolvedValue()
    await renderizar()
    const chamadasListar = vi.mocked(movimentacaoApi.listar).mock.calls.length
    const chamadasResumo = vi.mocked(movimentacaoApi.resumo).mock.calls.length
    vi.mocked(movimentacaoApi.listar).mockResolvedValue([SALARIO])
    vi.mocked(movimentacaoApi.resumo).mockResolvedValue({
      dataInicio: '2026-11-01',
      dataFim: '2026-11-30',
      totalReceitas: 5000,
      totalDespesas: 0,
      saldo: 5000,
    })

    await userEvent.click(screen.getByRole('button', { name: 'Excluir Supermercado' }))
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar' }))

    expect(movimentacaoApi.excluir).toHaveBeenCalledWith(2)
    expect(await screen.findByText('Movimentação excluída com sucesso.')).toBeInTheDocument()
    await waitFor(() => expect(screen.queryByText('Supermercado')).not.toBeInTheDocument())
    expect(vi.mocked(movimentacaoApi.listar).mock.calls.length).toBeGreaterThan(chamadasListar)
    expect(vi.mocked(movimentacaoApi.resumo).mock.calls.length).toBeGreaterThan(chamadasResumo)
    expect(await screen.findAllByText('R$ 5.000,00')).not.toHaveLength(0)
  })

  it('mostra o detail do backend quando a exclusão falha', async () => {
    vi.mocked(movimentacaoApi.excluir).mockRejectedValue(
      erroDaApi({
        status: 404,
        title: 'Movimentação não encontrada',
        detail: 'Movimentação com identificador 2 não encontrada.',
        codigo: 'MOVIMENTACAO_NAO_ENCONTRADA',
      }),
    )
    await renderizar()

    await userEvent.click(screen.getByRole('button', { name: 'Excluir Supermercado' }))
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Movimentação com identificador 2 não encontrada.')
  })
})
