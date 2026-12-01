import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { categoriaApi } from '../api/categoriaApi'
import { FiltrosRelatorio } from '../components/relatorios/FiltrosRelatorio'

vi.mock('../api/categoriaApi', () => ({ categoriaApi: { listar: vi.fn() } }))

const FILTROS = { dataInicio: '2026-11-01', dataFim: '2026-11-30', tipo: '', categoriaId: '' }

describe('FiltrosRelatorio', () => {
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date(2026, 10, 15, 12, 0))
    vi.mocked(categoriaApi.listar).mockResolvedValue([
      { id: 1, nome: 'Salário', tipo: 'RECEITA' },
      { id: 4, nome: 'Alimentação', tipo: 'DESPESA' },
    ])
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('atalhos preenchem o período (US1 cenário 5)', async () => {
    const onChange = vi.fn()
    render(<FiltrosRelatorio filtros={FILTROS} onChange={onChange} />)

    await userEvent.click(screen.getByRole('button', { name: 'Mês anterior' }))
    expect(onChange).toHaveBeenLastCalledWith({ dataInicio: '2026-10-01', dataFim: '2026-10-31' })
    await userEvent.click(screen.getByRole('button', { name: 'Últimos 3 meses' }))
    expect(onChange).toHaveBeenLastCalledWith({ dataInicio: '2026-09-01', dataFim: '2026-11-30' })
    await userEvent.click(screen.getByRole('button', { name: 'Este ano' }))
    expect(onChange).toHaveBeenLastCalledWith({ dataInicio: '2026-01-01', dataFim: '2026-12-31' })
    await userEvent.click(screen.getByRole('button', { name: 'Este mês' }))
    expect(onChange).toHaveBeenLastCalledWith({ dataInicio: '2026-11-01', dataFim: '2026-11-30' })
  })

  it('mostra as datas e altera uma delas', async () => {
    const onChange = vi.fn()
    render(<FiltrosRelatorio filtros={FILTROS} onChange={onChange} />)
    expect(screen.getByLabelText('De')).toHaveValue('2026-11-01')
    expect(screen.getByLabelText('Até')).toHaveValue('2026-11-30')
  })

  it('categorias acompanham o tipo escolhido (US3)', async () => {
    const onChange = vi.fn()
    const { rerender } = render(<FiltrosRelatorio filtros={FILTROS} onChange={onChange} />)
    await waitFor(() => expect(screen.getByRole('option', { name: 'Alimentação' })).toBeInTheDocument())

    await userEvent.selectOptions(screen.getByLabelText('Tipo'), 'DESPESA')
    expect(onChange).toHaveBeenLastCalledWith({ tipo: 'DESPESA', categoriaId: '' })

    rerender(<FiltrosRelatorio filtros={{ ...FILTROS, tipo: 'DESPESA' }} onChange={onChange} />)
    expect(screen.queryByRole('option', { name: 'Salário' })).not.toBeInTheDocument()
    await userEvent.selectOptions(screen.getByLabelText('Categoria'), '4')
    expect(onChange).toHaveBeenLastCalledWith({ categoriaId: '4' })
  })

  it('trocar para um tipo incompatível limpa a categoria', async () => {
    const onChange = vi.fn()
    render(<FiltrosRelatorio filtros={{ ...FILTROS, categoriaId: '4' }} onChange={onChange} />)
    await waitFor(() => expect(screen.getByRole('option', { name: 'Alimentação' })).toBeInTheDocument())

    await userEvent.selectOptions(screen.getByLabelText('Tipo'), 'RECEITA')
    expect(onChange).toHaveBeenLastCalledWith({ tipo: 'RECEITA', categoriaId: '' })
    await userEvent.selectOptions(screen.getByLabelText('Tipo'), 'DESPESA')
    expect(onChange).toHaveBeenLastCalledWith({ tipo: 'DESPESA', categoriaId: '4' })
  })
})
