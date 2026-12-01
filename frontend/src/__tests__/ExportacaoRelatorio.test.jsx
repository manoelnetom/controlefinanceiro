import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { relatorioApi } from '../api/relatorioApi'
import { ExportacaoRelatorio } from '../components/relatorios/ExportacaoRelatorio'
import { salvarArquivo } from '../utils/download'
import { erroDaApi } from './utilitarios'

vi.mock('../api/relatorioApi', () => ({ relatorioApi: { exportar: vi.fn() } }))
vi.mock('../utils/download', () => ({ salvarArquivo: vi.fn() }))

const FILTROS = { dataInicio: '2026-11-01', dataFim: '2026-11-30', tipo: 'DESPESA', categoriaId: '4' }
const REFERENCIA = { referenciaInicio: '2026-10-02', referenciaFim: '2026-10-31' }

describe('ExportacaoRelatorio (US6)', () => {
  beforeEach(() => {
    vi.mocked(relatorioApi.exportar).mockReset()
    vi.mocked(salvarArquivo).mockReset()
  })

  it('exporta o PDF com os filtros e a referência exibida', async () => {
    const blob = new Blob(['%PDF'])
    vi.mocked(relatorioApi.exportar).mockResolvedValue({ blob, contentDisposition: 'attachment; filename="r.pdf"' })
    render(<ExportacaoRelatorio filtros={FILTROS} referencia={REFERENCIA} />)

    await userEvent.click(screen.getByRole('button', { name: 'Exportar PDF' }))

    expect(relatorioApi.exportar).toHaveBeenCalledWith('pdf', FILTROS, { secao: 'resumo', ...REFERENCIA })
    await waitFor(() =>
      expect(salvarArquivo).toHaveBeenCalledWith(blob, 'relatorio.pdf', 'attachment; filename="r.pdf"'),
    )
  })

  it('exporta o CSV da seção escolhida', async () => {
    vi.mocked(relatorioApi.exportar).mockResolvedValue({ blob: new Blob(['x']), contentDisposition: undefined })
    render(<ExportacaoRelatorio filtros={FILTROS} referencia={null} />)

    await userEvent.selectOptions(screen.getByLabelText('Seção do CSV'), 'categorias')
    await userEvent.click(screen.getByRole('button', { name: 'Exportar CSV' }))

    expect(relatorioApi.exportar).toHaveBeenCalledWith('csv', FILTROS, { secao: 'categorias' })
    await waitFor(() =>
      expect(salvarArquivo).toHaveBeenCalledWith(expect.any(Blob), 'relatorio-categorias.csv', undefined),
    )
  })

  it('mostra "Gerando…" enquanto aguarda e o erro da API', async () => {
    let rejeitar
    vi.mocked(relatorioApi.exportar).mockReturnValue(new Promise((_, r) => (rejeitar = r)))
    render(<ExportacaoRelatorio filtros={FILTROS} referencia={null} />)

    await userEvent.click(screen.getByRole('button', { name: 'Exportar PDF' }))
    expect(screen.getByRole('button', { name: 'Gerando…' })).toBeDisabled()
    expect(screen.getByRole('button', { name: 'Exportar CSV' })).toBeDisabled()

    rejeitar(erroDaApi({ status: 400, detail: 'A data inicial deve ser anterior ou igual à data final.' }))
    expect(await screen.findByText('A data inicial deve ser anterior ou igual à data final.')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Exportar PDF' })).toBeEnabled()
  })
})
