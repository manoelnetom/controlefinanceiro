import { describe, expect, it } from 'vitest'
import { dataValida, esteAno, esteMes, mesAnterior, ultimos3Meses } from '../utils/periodos'

const HOJE = new Date(2026, 10, 15, 12, 0)

describe('atalhos de período (FR-003a)', () => {
  it('calcula os quatro atalhos a partir de 15/11/2026', () => {
    expect(esteMes(HOJE)).toEqual({ dataInicio: '2026-11-01', dataFim: '2026-11-30' })
    expect(mesAnterior(HOJE)).toEqual({ dataInicio: '2026-10-01', dataFim: '2026-10-31' })
    expect(ultimos3Meses(HOJE)).toEqual({ dataInicio: '2026-09-01', dataFim: '2026-11-30' })
    expect(esteAno(HOJE)).toEqual({ dataInicio: '2026-01-01', dataFim: '2026-12-31' })
  })

  it('vira o ano em janeiro', () => {
    const janeiro = new Date(2027, 0, 10)
    expect(mesAnterior(janeiro)).toEqual({ dataInicio: '2026-12-01', dataFim: '2026-12-31' })
    expect(ultimos3Meses(janeiro)).toEqual({ dataInicio: '2026-11-01', dataFim: '2027-01-31' })
  })

  it('respeita fevereiro em ano bissexto', () => {
    expect(esteMes(new Date(2028, 1, 10))).toEqual({ dataInicio: '2028-02-01', dataFim: '2028-02-29' })
  })

  it('valida datas AAAA-MM-DD', () => {
    expect(dataValida('2026-11-30')).toBe(true)
    expect(dataValida('30/11/2026')).toBe(false)
    expect(dataValida(null)).toBe(false)
  })
})
