import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { categoriaApi } from '../api/categoriaApi'
import { relatorioApi } from '../api/relatorioApi'
import { RelatoriosPage } from '../pages/RelatoriosPage'
import { CATEGORIAS, COMPARACAO, RESUMO, pagina } from './dadosRelatorio'
import { erroDaApi } from './utilitarios'

vi.mock('../api/relatorioApi', () => ({
  relatorioApi: {
    resumo: vi.fn(),
    categorias: vi.fn(),
    comparacao: vi.fn(),
    movimentacoes: vi.fn(),
    exportar: vi.fn(),
  },
}))
vi.mock('../api/categoriaApi', () => ({ categoriaApi: { listar: vi.fn() } }))

function MostrarBusca() {
  return <output data-testid="busca">{useLocation().search}</output>
}

function renderizar(entrada = '/relatorios') {
  render(
    <MemoryRouter initialEntries={[entrada]}>
      <Routes>
        <Route
          path="/relatorios"
          element={
            <>
              <RelatoriosPage />
              <MostrarBusca />
            </>
          }
        />
      </Routes>
    </MemoryRouter>,
  )
}

const blocoDoResumo = () => screen.getByRole('region', { name: 'Resumo do período' })

const busca = () => new URLSearchParams(screen.getByTestId('busca').textContent)

describe('RelatoriosPage', () => {
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date(2026, 10, 15, 12, 0))
    vi.mocked(relatorioApi.resumo).mockReset().mockResolvedValue(RESUMO)
    vi.mocked(relatorioApi.categorias).mockReset().mockResolvedValue(CATEGORIAS)
    vi.mocked(relatorioApi.comparacao).mockReset().mockResolvedValue(COMPARACAO)
    vi.mocked(relatorioApi.movimentacoes).mockReset().mockResolvedValue(pagina())
    vi.mocked(categoriaApi.listar).mockResolvedValue([
      { id: 3, nome: 'Moradia', tipo: 'DESPESA' },
      { id: 4, nome: 'Alimentação', tipo: 'DESPESA' },
    ])
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('sem período na URL abre o mês corrente sem reescrever a URL (FR-003)', async () => {
    renderizar()
    const filtros = { dataInicio: '2026-11-01', dataFim: '2026-11-30', tipo: '', categoriaId: '' }
    await waitFor(() => expect(relatorioApi.resumo).toHaveBeenCalledWith(filtros))
    expect(relatorioApi.categorias).toHaveBeenCalledWith(filtros)
    expect(relatorioApi.comparacao).toHaveBeenCalledWith(filtros, {})
    expect(relatorioApi.movimentacoes).toHaveBeenCalledWith(filtros, 0)
    expect(screen.getByRole('heading', { name: 'Relatórios' })).toBeInTheDocument()
    expect(screen.getByText('01/11/2026 a 30/11/2026')).toBeInTheDocument()
    expect(screen.getByTestId('busca')).toHaveTextContent('')
    expect(await within(blocoDoResumo()).findByText('R$ 5.800,50')).toBeInTheDocument()
  })

  it('lê período, filtros, referência e página da URL (FR-021)', async () => {
    renderizar(
      '/relatorios?dataInicio=2026-10-15&dataFim=2026-11-30&tipo=DESPESA&categoriaId=4&referenciaInicio=2025-10-15&referenciaFim=2025-11-30&pagina=2',
    )
    const filtros = { dataInicio: '2026-10-15', dataFim: '2026-11-30', tipo: 'DESPESA', categoriaId: '4' }
    await waitFor(() => expect(relatorioApi.resumo).toHaveBeenCalledWith(filtros))
    expect(relatorioApi.comparacao).toHaveBeenCalledWith(filtros, {
      referenciaInicio: '2025-10-15',
      referenciaFim: '2025-11-30',
    })
    expect(relatorioApi.movimentacoes).toHaveBeenCalledWith(filtros, 2)
  })

  it('cada seção mostra o próprio erro (FR-022)', async () => {
    vi.mocked(relatorioApi.categorias).mockRejectedValue(erroDaApi({ status: 500, detail: 'Falha nas categorias.' }))
    vi.mocked(relatorioApi.movimentacoes).mockRejectedValue(
      erroDaApi({ status: 500, detail: 'Falha no detalhamento.' }),
    )
    renderizar()

    const categorias = screen.getByRole('region', { name: 'Por categoria' })
    expect(await within(categorias).findByText('Falha nas categorias.')).toBeInTheDocument()
    const detalhamento = screen.getByRole('region', { name: 'Movimentações' })
    expect(await within(detalhamento).findByText('Falha no detalhamento.')).toBeInTheDocument()
    const resumo = screen.getByRole('region', { name: 'Resumo do período' })
    expect(await within(resumo).findByText('R$ 5.800,50')).toBeInTheDocument()
  })

  it('erro de período inválido aparece no bloco de resumo', async () => {
    vi.mocked(relatorioApi.resumo).mockRejectedValue(
      erroDaApi({ status: 400, detail: 'A data inicial deve ser anterior ou igual à data final.' }),
    )
    renderizar('/relatorios?dataInicio=2026-12-01&dataFim=2026-11-01')
    const resumo = screen.getByRole('region', { name: 'Resumo do período' })
    expect(
      await within(resumo).findByText('A data inicial deve ser anterior ou igual à data final.'),
    ).toBeInTheDocument()
  })

  it('atalho grava o período na URL e descarta página e referência', async () => {
    renderizar(
      '/relatorios?dataInicio=2026-11-01&dataFim=2026-11-30&pagina=1&referenciaInicio=2025-11-01&referenciaFim=2025-11-30&tipo=DESPESA',
    )
    await userEvent.click(screen.getByRole('button', { name: 'Mês anterior' }))

    expect(busca().get('dataInicio')).toBe('2026-10-01')
    expect(busca().get('dataFim')).toBe('2026-10-31')
    expect(busca().get('tipo')).toBe('DESPESA')
    expect(busca().has('pagina')).toBe(false)
    expect(busca().has('referenciaInicio')).toBe(false)
  })

  it('filtro de tipo vai para a URL e recarrega todas as seções (US3)', async () => {
    renderizar()
    await within(blocoDoResumo()).findByText('R$ 5.800,50')
    await userEvent.selectOptions(screen.getByLabelText('Tipo'), 'DESPESA')

    expect(busca().get('tipo')).toBe('DESPESA')
    const filtros = { dataInicio: '2026-11-01', dataFim: '2026-11-30', tipo: 'DESPESA', categoriaId: '' }
    await waitFor(() => expect(relatorioApi.resumo).toHaveBeenLastCalledWith(filtros))
    expect(relatorioApi.categorias).toHaveBeenLastCalledWith(filtros)
    expect(relatorioApi.comparacao).toHaveBeenLastCalledWith(filtros, {})
    expect(relatorioApi.movimentacoes).toHaveBeenLastCalledWith(filtros, 0)
  })

  it('escolher uma categoria filtra o detalhamento (FR-010)', async () => {
    renderizar()
    await userEvent.click(await screen.findByRole('button', { name: 'Alimentação' }))
    expect(busca().get('categoriaId')).toBe('4')
    await waitFor(() =>
      expect(relatorioApi.movimentacoes).toHaveBeenLastCalledWith(
        { dataInicio: '2026-11-01', dataFim: '2026-11-30', tipo: '', categoriaId: '4' },
        0,
      ),
    )
  })

  it('paginação e referência editada vão para a URL', async () => {
    vi.mocked(relatorioApi.movimentacoes).mockResolvedValue(pagina({ totalItens: 120, totalPaginas: 3 }))
    renderizar()
    await userEvent.click(await screen.findByRole('button', { name: 'Próxima' }))
    expect(busca().get('pagina')).toBe('1')

    await userEvent.click(await screen.findByRole('button', { name: 'Comparar' }))
    expect(busca().get('referenciaInicio')).toBe('2026-10-02')
    expect(busca().get('referenciaFim')).toBe('2026-10-31')
    expect(busca().get('pagina')).toBe('1')
  })
})
