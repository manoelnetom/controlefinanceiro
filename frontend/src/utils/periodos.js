import { paraDataIso } from './formatadores'

/**
 * Atalhos de período dos relatórios (FR-003a). Cada função recebe "hoje" (padrão: data atual)
 * e devolve { dataInicio, dataFim } em AAAA-MM-DD.
 */

function periodo(inicio, fim) {
  return { dataInicio: paraDataIso(inicio), dataFim: paraDataIso(fim) }
}

/** 15/11/2026 → 01/11/2026 a 30/11/2026 */
export function esteMes(hoje = new Date()) {
  return periodo(new Date(hoje.getFullYear(), hoje.getMonth(), 1), new Date(hoje.getFullYear(), hoje.getMonth() + 1, 0))
}

/** 15/11/2026 → 01/10/2026 a 31/10/2026 (janeiro → dezembro do ano anterior) */
export function mesAnterior(hoje = new Date()) {
  return periodo(new Date(hoje.getFullYear(), hoje.getMonth() - 1, 1), new Date(hoje.getFullYear(), hoje.getMonth(), 0))
}

/** 15/11/2026 → 01/09/2026 a 30/11/2026 (3 meses civis terminando no atual) */
export function ultimos3Meses(hoje = new Date()) {
  return periodo(
    new Date(hoje.getFullYear(), hoje.getMonth() - 2, 1),
    new Date(hoje.getFullYear(), hoje.getMonth() + 1, 0),
  )
}

/** 15/11/2026 → 01/01/2026 a 31/12/2026 */
export function esteAno(hoje = new Date()) {
  return periodo(new Date(hoje.getFullYear(), 0, 1), new Date(hoje.getFullYear(), 11, 31))
}

const DATA_ISO = /^\d{4}-(0[1-9]|1[0-2])-(0[1-9]|[12]\d|3[01])$/

export function dataValida(texto) {
  return typeof texto === 'string' && DATA_ISO.test(texto)
}
