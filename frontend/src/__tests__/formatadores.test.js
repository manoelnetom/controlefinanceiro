import { describe, expect, it } from 'vitest'
import {
  converterValor,
  formatarData,
  formatarMoeda,
  formatarValorParaEdicao,
  mesCorrente,
} from '../utils/formatadores'

describe('formatarMoeda', () => {
  it('usa o padrão brasileiro com espaço comum após R$', () => {
    expect(formatarMoeda(1234.56)).toBe('R$ 1.234,56')
    expect(formatarMoeda(5000)).toBe('R$ 5.000,00')
    expect(formatarMoeda(0)).toBe('R$ 0,00')
  })

  it('exibe negativos como -R$', () => {
    expect(formatarMoeda(-120)).toBe('-R$ 120,00')
  })
})

describe('formatarData', () => {
  it('converte AAAA-MM-DD em DD/MM/AAAA sem deslocamento de fuso', () => {
    expect(formatarData('2026-11-05')).toBe('05/11/2026')
    expect(formatarData('2026-01-01')).toBe('01/01/2026')
  })
})

describe('mesCorrente', () => {
  it('vai do dia 1º ao último dia do mês', () => {
    expect(mesCorrente(new Date(2026, 11, 1))).toEqual({ dataInicio: '2026-12-01', dataFim: '2026-12-31' })
    expect(mesCorrente(new Date(2026, 1, 15))).toEqual({ dataInicio: '2026-02-01', dataFim: '2026-02-28' })
    expect(mesCorrente(new Date(2028, 1, 10))).toEqual({ dataInicio: '2028-02-01', dataFim: '2028-02-29' })
  })
})

describe('converterValor', () => {
  it('aceita vírgula decimal e ponto de milhar', () => {
    expect(converterValor('1.234,56')).toBe(1234.56)
    expect(converterValor('10,5')).toBe(10.5)
    expect(converterValor(' 350,75 ')).toBe(350.75)
    expect(converterValor('5000')).toBe(5000)
    expect(converterValor('1.000')).toBe(1000)
  })

  it('aceita ponto decimal quando não há vírgula nem grupos de milhar', () => {
    expect(converterValor('10.55')).toBe(10.55)
  })

  it('retorna null para texto inválido ou vazio', () => {
    expect(converterValor('abc')).toBeNull()
    expect(converterValor('')).toBeNull()
    expect(converterValor('1,2,3')).toBeNull()
  })
})

describe('formatarValorParaEdicao', () => {
  it('mostra o valor com vírgula decimal', () => {
    expect(formatarValorParaEdicao(350.75)).toBe('350,75')
    expect(formatarValorParaEdicao(1234.5)).toBe('1.234,50')
  })
})
