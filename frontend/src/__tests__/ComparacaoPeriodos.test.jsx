import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { ComparacaoPeriodos } from '../components/relatorios/ComparacaoPeriodos'
import { COMPARACAO } from './dadosRelatorio'

describe('ComparacaoPeriodos (US5)', () => {
  it('mostra a referência sugerida, o gráfico e as diferenças', () => {
    render(<ComparacaoPeriodos comparacao={COMPARACAO} tipo="" onMudarReferencia={() => {}} />)

    expect(screen.getByLabelText('Referência de')).toHaveValue('2026-10-02')
    expect(screen.getByLabelText('Até')).toHaveValue('2026-10-31')
    expect(
      screen.getByRole('img', { name: 'Comparação: 01/11/2026 a 30/11/2026 comparado com 02/10/2026 a 31/10/2026' }),
    ).toBeInTheDocument()
    const saldo = within(screen.getByRole('table')).getByRole('rowheader', { name: 'Saldo' }).closest('tr')
    expect(saldo).toHaveTextContent('R$ 4.249,75')
    expect(saldo).toHaveTextContent('R$ 3.759,40')
    expect(saldo).toHaveTextContent('+R$ 490,35')
    expect(saldo).toHaveTextContent('+13,0%')
  })

  it('referência zerada aparece como sem base de comparação', () => {
    const semBase = { ...COMPARACAO, receitas: { absoluta: 5800.5, percentual: null } }
    render(<ComparacaoPeriodos comparacao={semBase} tipo="" onMudarReferencia={() => {}} />)
    const receitas = screen.getByRole('rowheader', { name: 'Receitas' }).closest('tr')
    expect(receitas).toHaveTextContent('sem base de comparação')
    expect(receitas).toHaveTextContent('+R$ 5.800,50')
  })

  it('editar a referência pede nova comparação; voltar usa o período anterior', async () => {
    const onMudarReferencia = vi.fn()
    render(<ComparacaoPeriodos comparacao={COMPARACAO} tipo="" onMudarReferencia={onMudarReferencia} />)

    const inicio = screen.getByLabelText('Referência de')
    await userEvent.clear(inicio)
    await userEvent.type(inicio, '2025-11-01')
    const fim = screen.getByLabelText('Até')
    await userEvent.clear(fim)
    await userEvent.type(fim, '2025-11-30')
    await userEvent.click(screen.getByRole('button', { name: 'Comparar' }))
    expect(onMudarReferencia).toHaveBeenLastCalledWith({ referenciaInicio: '2025-11-01', referenciaFim: '2025-11-30' })

    await userEvent.click(screen.getByRole('button', { name: 'Usar período anterior' }))
    expect(onMudarReferencia).toHaveBeenLastCalledWith(null)
  })

  it('com filtro de tipo esconde a linha do outro tipo', () => {
    render(<ComparacaoPeriodos comparacao={COMPARACAO} tipo="DESPESA" onMudarReferencia={() => {}} />)
    expect(screen.queryByRole('rowheader', { name: 'Receitas' })).not.toBeInTheDocument()
    expect(screen.getByRole('rowheader', { name: 'Despesas' })).toBeInTheDocument()
  })
})
