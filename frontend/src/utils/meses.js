/** Utilitários de mês no formato "AAAA-MM" (Dashboard — período sempre mês civil). */

const FORMATO_MES = /^\d{4}-(0[1-9]|1[0-2])$/

function partes(mes) {
  const [ano, numero] = mes.split('-').map(Number)
  return { ano, numero }
}

function paraMes(ano, numero) {
  return `${ano}-${String(numero).padStart(2, '0')}`
}

export function mesCorrenteIso(hoje = new Date()) {
  return paraMes(hoje.getFullYear(), hoje.getMonth() + 1)
}

export function mesValido(texto) {
  return typeof texto === 'string' && FORMATO_MES.test(texto)
}

export function mesAnterior(mes) {
  const { ano, numero } = partes(mes)
  return numero === 1 ? paraMes(ano - 1, 12) : paraMes(ano, numero - 1)
}

export function mesSeguinte(mes) {
  const { ano, numero } = partes(mes)
  return numero === 12 ? paraMes(ano + 1, 1) : paraMes(ano, numero + 1)
}

/** "2026-02" → { dataInicio: "2026-02-01", dataFim: "2026-02-28" } */
export function periodoDoMes(mes) {
  const { ano, numero } = partes(mes)
  const ultimoDia = new Date(ano, numero, 0).getDate()
  return { dataInicio: `${mes}-01`, dataFim: `${mes}-${String(ultimoDia).padStart(2, '0')}` }
}
