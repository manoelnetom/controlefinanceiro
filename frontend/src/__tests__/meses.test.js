import { describe, expect, it } from 'vitest'
import { mesAnterior, mesCorrenteIso, mesSeguinte, mesValido, periodoDoMes } from '../utils/meses'

describe('meses', () => {
  it('mesCorrenteIso devolve AAAA-MM', () => {
    expect(mesCorrenteIso(new Date(2026, 10, 15))).toBe('2026-11')
    expect(mesCorrenteIso(new Date(2026, 0, 1))).toBe('2026-01')
  })

  it('mesValido aceita apenas AAAA-MM com mês de 01 a 12', () => {
    expect(mesValido('2026-11')).toBe(true)
    expect(mesValido('2026-13')).toBe(false)
    expect(mesValido('2026-00')).toBe(false)
    expect(mesValido('11-2026')).toBe(false)
    expect(mesValido(null)).toBe(false)
  })

  it('navega entre meses atravessando o ano', () => {
    expect(mesAnterior('2026-01')).toBe('2025-12')
    expect(mesAnterior('2026-11')).toBe('2026-10')
    expect(mesSeguinte('2026-12')).toBe('2027-01')
    expect(mesSeguinte('2026-03')).toBe('2026-04')
  })

  it('periodoDoMes devolve o primeiro e o último dia', () => {
    expect(periodoDoMes('2026-02')).toEqual({ dataInicio: '2026-02-01', dataFim: '2026-02-28' })
    expect(periodoDoMes('2028-02')).toEqual({ dataInicio: '2028-02-01', dataFim: '2028-02-29' })
    expect(periodoDoMes('2026-11')).toEqual({ dataInicio: '2026-11-01', dataFim: '2026-11-30' })
    expect(periodoDoMes('2026-12')).toEqual({ dataInicio: '2026-12-01', dataFim: '2026-12-31' })
  })
})
