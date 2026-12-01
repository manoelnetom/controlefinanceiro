import { useId } from 'react'
import { mesAnterior, mesCorrenteIso, mesSeguinte } from '../../utils/meses'

const NOMES_DOS_MESES = [
  'janeiro', 'fevereiro', 'março', 'abril', 'maio', 'junho',
  'julho', 'agosto', 'setembro', 'outubro', 'novembro', 'dezembro',
]

/**
 * Seleção do mês analisado (US2). O período é sempre um mês civil — não há intervalo livre
 * (Clarification Q1). Usa selects de mês e ano porque <input type="month"> não funciona no Firefox.
 */
export function SeletorDeMes({ mes, onChange }) {
  const id = useId()
  const [ano, numero] = mes.split('-').map(Number)
  const atual = mesCorrenteIso()
  const anoAtual = Number(atual.slice(0, 4))
  const anos = [...new Set([...Array.from({ length: 11 }, (_, i) => anoAtual - 5 + i), ano])].sort((a, b) => a - b)

  const mudar = (novoAno, novoNumero) => onChange(`${novoAno}-${String(novoNumero).padStart(2, '0')}`)

  return (
    <div className="seletor-mes" role="group" aria-label="Mês analisado">
      <button type="button" className="botao-secundario" onClick={() => onChange(mesAnterior(mes))}>
        ‹ Mês anterior
      </button>
      <button type="button" className="botao-secundario" onClick={() => onChange(mesSeguinte(mes))}>
        Próximo mês ›
      </button>
      <div className="campo">
        <label htmlFor={`${id}-mes`}>Mês</label>
        <select id={`${id}-mes`} value={numero} onChange={(e) => mudar(ano, Number(e.target.value))}>
          {NOMES_DOS_MESES.map((nome, indice) => (
            <option key={nome} value={indice + 1}>
              {nome}
            </option>
          ))}
        </select>
      </div>
      <div className="campo">
        <label htmlFor={`${id}-ano`}>Ano</label>
        <select id={`${id}-ano`} value={ano} onChange={(e) => mudar(Number(e.target.value), numero)}>
          {anos.map((opcao) => (
            <option key={opcao} value={opcao}>
              {opcao}
            </option>
          ))}
        </select>
      </div>
      <button type="button" onClick={() => onChange(atual)} disabled={mes === atual}>
        Mês atual
      </button>
    </div>
  )
}
