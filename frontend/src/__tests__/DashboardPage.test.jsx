import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { dashboardApi } from '../api/dashboardApi'
import { movimentacaoApi } from '../api/movimentacaoApi'
import { DashboardPage } from '../pages/DashboardPage'
import { erroDaApi } from './utilitarios'

vi.mock('../api/movimentacaoApi', () => ({ movimentacaoApi: { listar: vi.fn() } }))
vi.mock('../api/dashboardApi', () => ({
  dashboardApi: { indicadores: vi.fn(), evolucao: vi.fn(), despesasPorCategoria: vi.fn() },
}))

const ZERO = { atual: 0, anterior: 0, variacaoPercentual: null, tendencia: 'ESTAVEL', favoravel: null }

function MostrarBusca() {
  return <output data-testid="busca">{useLocation().search}</output>
}

function renderizarDashboard(entrada = '/dashboard') {
  render(
    <MemoryRouter initialEntries={[entrada]}>
      <Routes>
        <Route
          path="/dashboard"
          element={
            <>
              <DashboardPage />
              <MostrarBusca />
            </>
          }
        />
      </Routes>
    </MemoryRouter>,
  )
}

describe('DashboardPage — mês na URL', () => {
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date(2026, 10, 15, 12, 0))
    vi.mocked(dashboardApi.indicadores).mockReset()
    vi.mocked(dashboardApi.indicadores).mockImplementation(async (mes) => ({
      mes,
      receitas: ZERO,
      despesas: ZERO,
      saldo: { ...ZERO, diferenca: 0 },
    }))
    vi.mocked(dashboardApi.evolucao).mockReset()
    vi.mocked(dashboardApi.evolucao).mockImplementation(async (mes) => ({
      mesFinal: mes,
      meses: ['2026-06', '2026-07', '2026-08', '2026-09', '2026-10', mes].map((m) => ({
        mes: m,
        receitas: 0,
        despesas: 0,
        saldo: 0,
      })),
    }))
    vi.mocked(movimentacaoApi.listar).mockReset()
    vi.mocked(movimentacaoApi.listar).mockResolvedValue([])
    vi.mocked(dashboardApi.despesasPorCategoria).mockReset()
    vi.mocked(dashboardApi.despesasPorCategoria).mockImplementation(async (mes) => ({
      mes,
      totalDespesas: 0,
      categorias: [],
    }))
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('sem ?mes= mostra o mês corrente', () => {
    renderizarDashboard()
    expect(screen.getByRole('heading', { name: 'Dashboard' })).toBeInTheDocument()
    expect(screen.getByText('novembro de 2026')).toBeInTheDocument()
  })

  it('mês inválido na URL cai no mês corrente sem erro', () => {
    renderizarDashboard('/dashboard?mes=2026-13')
    expect(screen.getByText('novembro de 2026')).toBeInTheDocument()
  })

  it('usa o mês válido informado na URL', () => {
    renderizarDashboard('/dashboard?mes=2026-03')
    expect(screen.getByText('março de 2026')).toBeInTheDocument()
  })

  it('carrega os indicadores do mês da URL', async () => {
    renderizarDashboard('/dashboard?mes=2026-11')
    expect(await screen.findByLabelText('Indicadores do mês')).toBeInTheDocument()
    expect(dashboardApi.indicadores).toHaveBeenCalledWith('2026-11')
  })

  it('erro da API aparece dentro do bloco de indicadores', async () => {
    vi.mocked(dashboardApi.indicadores).mockRejectedValue(
      erroDaApi({ status: 500, title: 'Erro interno', detail: 'Ocorreu um erro inesperado.', codigo: 'ERRO_INTERNO' }),
    )
    renderizarDashboard('/dashboard?mes=2026-11')
    const bloco = await screen.findByRole('region', { name: 'Indicadores' })
    expect(within(bloco).getByRole('alert')).toHaveTextContent('Ocorreu um erro inesperado.')
  })

  it('navegar de mês atualiza a URL e recarrega os blocos', async () => {
    renderizarDashboard('/dashboard?mes=2026-11')
    await screen.findByLabelText('Indicadores do mês')

    await userEvent.click(screen.getByRole('button', { name: '‹ Mês anterior' }))

    await waitFor(() => expect(screen.getByTestId('busca')).toHaveTextContent('?mes=2026-10'))
    expect(dashboardApi.indicadores).toHaveBeenLastCalledWith('2026-10')
    expect(screen.getByText('outubro de 2026', { selector: '.legenda-periodo' })).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Mês atual' }))
    await waitFor(() => expect(screen.getByTestId('busca')).toHaveTextContent('?mes=2026-11'))
    expect(dashboardApi.indicadores).toHaveBeenLastCalledWith('2026-11')
  })

  it('pede as 5 últimas movimentações do mês', async () => {
    renderizarDashboard('/dashboard?mes=2026-11')
    expect(await screen.findByText('Nenhuma movimentação neste mês.')).toBeInTheDocument()
    expect(movimentacaoApi.listar).toHaveBeenCalledWith({ dataInicio: '2026-11-01', dataFim: '2026-11-30', limite: 5 })
  })

  it('falha em um bloco não impede os demais (FR-017)', async () => {
    vi.mocked(dashboardApi.evolucao).mockRejectedValue(
      erroDaApi({
        status: 500,
        title: 'Erro interno',
        detail: 'Falha ao carregar a evolução.',
        codigo: 'ERRO_INTERNO',
      }),
    )
    renderizarDashboard('/dashboard?mes=2026-11')

    const evolucao = await screen.findByRole('region', { name: 'Evolução dos últimos 6 meses' })
    expect(await within(evolucao).findByRole('alert')).toHaveTextContent('Falha ao carregar a evolução.')
    expect(await screen.findByLabelText('Indicadores do mês')).toBeInTheDocument()
    expect(await screen.findByText('Nenhuma despesa em novembro de 2026.')).toBeInTheDocument()
    expect(await screen.findByText('Nenhuma movimentação neste mês.')).toBeInTheDocument()
  })

  it('liga ao relatório do mês exibido (link da 004)', async () => {
    renderizarDashboard('/dashboard?mes=2026-10')
    expect(await screen.findByRole('link', { name: 'Ver relatório do mês' })).toHaveAttribute(
      'href',
      '/relatorios?dataInicio=2026-10-01&dataFim=2026-10-31',
    )
  })
})
