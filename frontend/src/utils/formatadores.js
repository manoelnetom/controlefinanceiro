/**
 * Formatação no padrão brasileiro (FR-019). Valores monetários chegam da API como número JSON;
 * o frontend apenas exibe — todos os cálculos financeiros são feitos no backend (BigDecimal).
 */

const MOEDA = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })
const DECIMAL = new Intl.NumberFormat('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })

/** 1234.56 → "R$ 1.234,56"; -120 → "-R$ 120,00" (espaço comum no lugar do espaço inseparável). */
export function formatarMoeda(valor) {
  return MOEDA.format(Number(valor)).replace(/ /g, ' ')
}

/** Valor com sinal na listagem: receitas "+ R$ …" e despesas "- R$ …" (FR-019, FR-020). */
export function valorComSinal({ tipo, valor }) {
  return `${tipo === 'RECEITA' ? '+' : '-'} ${formatarMoeda(valor)}`
}

/** "2026-11-05" → "05/11/2026", sem conversão de fuso horário. */
export function formatarData(dataIso) {
  const [ano, mes, dia] = dataIso.split('-')
  return `${dia}/${mes}/${ano}`
}

/** Data local → "AAAA-MM-DD". */
export function paraDataIso(data) {
  const mes = String(data.getMonth() + 1).padStart(2, '0')
  const dia = String(data.getDate()).padStart(2, '0')
  return `${data.getFullYear()}-${mes}-${dia}`
}

/** Período do mês corrente: do dia 1º ao último dia (Clarification Q2). */
export function mesCorrente(hoje = new Date()) {
  const inicio = new Date(hoje.getFullYear(), hoje.getMonth(), 1)
  const fim = new Date(hoje.getFullYear(), hoje.getMonth() + 1, 0)
  return { dataInicio: paraDataIso(inicio), dataFim: paraDataIso(fim) }
}

/**
 * Converte o texto digitado em número: "1.234,56" → 1234.56, "10,5" → 10.5.
 * Sem vírgula, pontos em grupos de três dígitos são milhar ("1.000"); caso contrário, decimal ("10.55").
 * Retorna null quando o texto não é um número válido.
 */
export function converterValor(texto) {
  const limpo = String(texto ?? '').trim()
  if (limpo === '') return null
  let normalizado
  if (limpo.includes(',')) {
    if (!/^\d{1,3}(\.\d{3})*,\d+$|^\d+,\d+$/.test(limpo)) return null
    normalizado = limpo.replace(/\./g, '').replace(',', '.')
  } else if (/^\d{1,3}(\.\d{3})+$/.test(limpo)) {
    normalizado = limpo.replace(/\./g, '')
  } else {
    normalizado = limpo
  }
  return /^\d+(\.\d+)?$/.test(normalizado) ? Number(normalizado) : null
}

/** 350.75 → "350,75" (preenchimento do campo de valor na edição). */
export function formatarValorParaEdicao(valor) {
  return DECIMAL.format(Number(valor))
}

const MESES = [
  'janeiro', 'fevereiro', 'março', 'abril', 'maio', 'junho',
  'julho', 'agosto', 'setembro', 'outubro', 'novembro', 'dezembro',
]

/** 25 → "25,0%"; -3.25 → "-3,3%" (uma casa decimal, arredondamento meio para cima). */
export function formatarPercentual(valor) {
  const arredondado = Math.sign(valor) * Math.round(Math.abs(Number(valor)) * 10) / 10
  return `${arredondado.toFixed(1).replace('.', ',')}%`
}

/** "2026-11" → "novembro de 2026" */
export function nomeDoMes(mes) {
  const [ano, numero] = mes.split('-')
  return `${MESES[Number(numero) - 1]} de ${ano}`
}

/** "2026-11" → "nov/2026" */
export function nomeCurtoDoMes(mes) {
  const [ano, numero] = mes.split('-')
  return `${MESES[Number(numero) - 1].slice(0, 3)}/${ano}`
}

/** Diferença com sinal explícito: 490.35 → "+R$ 490,35"; -120 → "-R$ 120,00"; 0 → "R$ 0,00". */
export function formatarDiferenca(valor) {
  const numero = Number(valor)
  return numero > 0 ? `+${formatarMoeda(numero)}` : formatarMoeda(numero)
}
