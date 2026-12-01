import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { SeletorDeMes } from '../components/dashboard/SeletorDeMes'

describe('SeletorDeMes', () => {
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date(2026, 10, 15, 12, 0))
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('navega para o mês anterior e o próximo, atravessando o ano', async () => {
    const onChange = vi.fn()
    const { rerender } = render(<SeletorDeMes mes="2026-11" onChange={onChange} />)
    await userEvent.click(screen.getByRole('button', { name: '‹ Mês anterior' }))
    expect(onChange).toHaveBeenLastCalledWith('2026-10')

    rerender(<SeletorDeMes mes="2026-12" onChange={onChange} />)
    await userEvent.click(screen.getByRole('button', { name: 'Próximo mês ›' }))
    expect(onChange).toHaveBeenLastCalledWith('2027-01')
  })

  it('escolhe mês e ano pelos seletores', async () => {
    const onChange = vi.fn()
    const { rerender } = render(<SeletorDeMes mes="2026-11" onChange={onChange} />)
    await userEvent.selectOptions(screen.getByLabelText('Mês'), 'março')
    expect(onChange).toHaveBeenLastCalledWith('2026-03')

    rerender(<SeletorDeMes mes="2026-03" onChange={onChange} />)
    await userEvent.selectOptions(screen.getByLabelText('Ano'), '2025')
    expect(onChange).toHaveBeenLastCalledWith('2025-03')
  })

  it('"Mês atual" volta ao mês corrente e fica desabilitado quando já está nele', async () => {
    const onChange = vi.fn()
    const { rerender } = render(<SeletorDeMes mes="2026-03" onChange={onChange} />)
    await userEvent.click(screen.getByRole('button', { name: 'Mês atual' }))
    expect(onChange).toHaveBeenLastCalledWith('2026-11')

    rerender(<SeletorDeMes mes="2026-11" onChange={onChange} />)
    expect(screen.getByRole('button', { name: 'Mês atual' })).toBeDisabled()
  })

  it('oferece anos do corrente ± 5 e inclui o ano selecionado', () => {
    render(<SeletorDeMes mes="2010-05" onChange={vi.fn()} />)
    const anos = within(screen.getByLabelText('Ano'))
      .getAllByRole('option')
      .map((opcao) => opcao.textContent)
    expect(anos).toContain('2010')
    expect(anos).toContain('2021')
    expect(anos).toContain('2031')
  })

  it('não oferece intervalo livre de datas (Clarification Q1)', () => {
    const { container } = render(<SeletorDeMes mes="2026-11" onChange={vi.fn()} />)
    expect(container.querySelector('input[type="date"]')).toBeNull()
  })
})
