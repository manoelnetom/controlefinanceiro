import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { categoriaApi } from '../api/categoriaApi'
import { movimentacaoApi } from '../api/movimentacaoApi'
import { MovimentacoesPage } from '../pages/MovimentacoesPage'
import { erroDaApi } from './utilitarios'

vi.mock('../api/categoriaApi', () => ({ categoriaApi: { listar: vi.fn() } }))
vi.mock('../api/movimentacaoApi', () => ({
  movimentacaoApi: { listar: vi.fn(), resumo: vi.fn(), excluir: vi.fn() },
}))

const CATEGORIAS = [
  { id: 1, nome: 'Salário', tipo: 'RECEITA', descricao: null },
  { id: 2, nome: 'Alimentação', tipo: 'DESPESA', descricao: null },
]

const MOVIMENTACOES = [
  { id: 2, descricao: 'Supermercado', valor: 350.75, data: '2026-11-10', tipo: 'DESPESA', categoriaId: 2, categoriaNome: 'Alimentação' },
  { id: 1, descricao: 'Salário de novembro', valor: 5000, data: '2026-11-05', tipo: 'RECEITA', categoriaId: 1, categoriaNome: 'Salário' },
]

function MostrarBusca() {
  return <output data-testid="busca">{useLocation().search}</output>
}

function renderizar(entrada = '/movimentacoes') {
  render(
    <MemoryRouter initialEntries={[entrada]}>
      <Routes>
        <Route
          path="/movimentacoes"
          element={
            <>
              <MovimentacoesPage />
              <MostrarBusca />
            </>
          }
        />
      </Routes>
    </MemoryRouter>,
  )
}

describe('MovimentacoesPage — consulta e filtros', () => {
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date(2026, 11, 1, 12, 0))
    vi.mocked(categoriaApi.listar).mockResolvedValue(CATEGORIAS)
    vi.mocked(movimentacaoApi.listar).mockReset()
    vi.mocked(movimentacaoApi.listar).mockResolvedValue(MOVIMENTACOES)
    vi.mocked(movimentacaoApi.resumo).mockResolvedValue({
      dataInicio: '2026-12-01',
      dataFim: '2026-12-31',
      totalReceitas: 0,
      totalDespesas: 0,
      saldo: 0,
    })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('sem parâmetros na URL aplica o mês corrente', async () => {
    renderizar()

    await screen.findByRole('list', { name: 'Movimentações' })
    expect(movimentacaoApi.listar).toHaveBeenCalledWith({
      tipo: '',
      categoriaId: '',
      dataInicio: '2026-12-01',
      dataFim: '2026-12-31',
    })
    expect(screen.getByLabelText('De')).toHaveValue('2026-12-01')
    expect(screen.getByLabelText('Até')).toHaveValue('2026-12-31')
  })

  it('exibe data, descrição, categoria, tipo e valor com sinal no padrão brasileiro', async () => {
    renderizar()

    const itens = within(await screen.findByRole('list', { name: 'Movimentações' })).getAllByRole('listitem')
    expect(itens).toHaveLength(2)
    expect(within(itens[0]).getByText('10/11/2026')).toBeInTheDocument()
    expect(within(itens[0]).getByText('Supermercado')).toBeInTheDocument()
    expect(within(itens[0]).getByText('Alimentação')).toBeInTheDocument()
    expect(within(itens[0]).getByText('Despesa')).toBeInTheDocument()
    expect(within(itens[0]).getByText('- R$ 350,75')).toHaveClass('valor-despesa')
    expect(within(itens[1]).getByText('Receita')).toBeInTheDocument()
    expect(within(itens[1]).getByText('+ R$ 5.000,00')).toHaveClass('valor-receita')
  })

  it('aplica filtros de tipo, categoria e período e os reflete na URL', async () => {
    renderizar()
    await screen.findByRole('list', { name: 'Movimentações' })

    await userEvent.selectOptions(screen.getByLabelText('Tipo'), 'DESPESA')
    await waitFor(() => expect(screen.getByTestId('busca')).toHaveTextContent('tipo=DESPESA'))
    expect(movimentacaoApi.listar).toHaveBeenLastCalledWith(expect.objectContaining({ tipo: 'DESPESA' }))

    await userEvent.selectOptions(screen.getByLabelText('Categoria'), 'Alimentação')
    await waitFor(() => expect(screen.getByTestId('busca')).toHaveTextContent('categoriaId=2'))
    expect(movimentacaoApi.listar).toHaveBeenLastCalledWith({
      tipo: 'DESPESA',
      categoriaId: '2',
      dataInicio: '2026-12-01',
      dataFim: '2026-12-31',
    })
  })

  it('com tipo selecionado, o filtro de categoria mostra apenas as daquele tipo', async () => {
    renderizar('/movimentacoes?tipo=RECEITA&dataInicio=2026-11-01&dataFim=2026-11-30')
    await screen.findByRole('list', { name: 'Movimentações' })

    const opcoes = within(screen.getByLabelText('Categoria'))
      .getAllByRole('option')
      .map((opcao) => opcao.textContent)
    expect(opcoes).toEqual(['Todas', 'Salário'])
  })

  it('"Todo o período" remove as datas e "Limpar filtros" volta ao mês corrente', async () => {
    renderizar('/movimentacoes?tipo=DESPESA&dataInicio=2026-11-01&dataFim=2026-11-30')
    await screen.findByRole('list', { name: 'Movimentações' })

    await userEvent.click(screen.getByRole('button', { name: 'Todo o período' }))
    await waitFor(() => expect(screen.getByTestId('busca')).toHaveTextContent('periodo=todos'))
    expect(movimentacaoApi.listar).toHaveBeenLastCalledWith({ tipo: 'DESPESA', categoriaId: '', dataInicio: '', dataFim: '' })

    await userEvent.click(screen.getByRole('button', { name: 'Limpar filtros' }))
    await waitFor(() => expect(screen.getByTestId('busca')).toBeEmptyDOMElement())
    expect(movimentacaoApi.listar).toHaveBeenLastCalledWith({
      tipo: '',
      categoriaId: '',
      dataInicio: '2026-12-01',
      dataFim: '2026-12-31',
    })
  })

  it('mostra mensagem quando nenhuma movimentação atende aos filtros', async () => {
    vi.mocked(movimentacaoApi.listar).mockResolvedValue([])
    renderizar()

    expect(await screen.findByText('Nenhuma movimentação encontrada.')).toBeInTheDocument()
  })

  it('mostra o erro da API', async () => {
    vi.mocked(movimentacaoApi.listar).mockRejectedValue(
      erroDaApi({ status: 400, title: 'Período inválido', detail: 'A data inicial deve ser anterior ou igual à data final.', codigo: 'PERIODO_INVALIDO' }),
    )
    renderizar('/movimentacoes?dataInicio=2026-12-01&dataFim=2026-11-01')

    expect(await screen.findByText('A data inicial deve ser anterior ou igual à data final.')).toBeInTheDocument()
  })

  it('o resumo acompanha só o período: filtrar tipo ou categoria não o recarrega (Clarification Q1)', async () => {
    vi.mocked(movimentacaoApi.resumo).mockResolvedValue({
      dataInicio: '2026-11-01',
      dataFim: '2026-11-30',
      totalReceitas: 5800.5,
      totalDespesas: 1550.75,
      saldo: 4249.75,
    })
    renderizar('/movimentacoes?dataInicio=2026-11-01&dataFim=2026-11-30')
    expect(await screen.findByText('R$ 4.249,75')).toBeInTheDocument()
    expect(movimentacaoApi.resumo).toHaveBeenCalledWith({ dataInicio: '2026-11-01', dataFim: '2026-11-30' })
    const chamadasAntes = vi.mocked(movimentacaoApi.resumo).mock.calls.length

    await userEvent.selectOptions(screen.getByLabelText('Tipo'), 'DESPESA')
    await userEvent.selectOptions(screen.getByLabelText('Categoria'), 'Alimentação')
    await waitFor(() => expect(screen.getByTestId('busca')).toHaveTextContent('categoriaId=2'))
    expect(vi.mocked(movimentacaoApi.resumo).mock.calls.length).toBe(chamadasAntes)
    expect(screen.getByText('R$ 4.249,75')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Todo o período' }))
    await waitFor(() => expect(movimentacaoApi.resumo).toHaveBeenLastCalledWith({ dataInicio: '', dataFim: '' }))
  })
})
