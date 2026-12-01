import { formatarData, formatarMoeda } from '../utils/formatadores'
import { Mensagem } from './Mensagem'

function legendaDoPeriodo({ dataInicio, dataFim }) {
  if (dataInicio && dataFim) return `${formatarData(dataInicio)} a ${formatarData(dataFim)}`
  if (dataInicio) return `A partir de ${formatarData(dataInicio)}`
  if (dataFim) return `Até ${formatarData(dataFim)}`
  return 'Todo o período'
}

/**
 * Resumo do período selecionado: receitas, despesas e saldo (RF09). O saldo negativo é
 * destacado por cor, sinal e texto (FR-020).
 */
export function ResumoFinanceiro({ resumo, carregando = false, erro }) {
  if (erro) return <Mensagem tipo="erro">{erro}</Mensagem>
  if (!resumo || carregando) return <p>Carregando resumo...</p>

  const saldoNegativo = Number(resumo.saldo) < 0

  return (
    <section aria-label="Resumo do período">
      <p className="legenda-periodo">{legendaDoPeriodo(resumo)}</p>
      <div className="resumo">
        <div className="cartao-resumo">
          <span className="rotulo">Receitas</span>
          <span className="valor valor-receita">{formatarMoeda(resumo.totalReceitas)}</span>
        </div>
        <div className="cartao-resumo">
          <span className="rotulo">Despesas</span>
          <span className="valor valor-despesa">{formatarMoeda(resumo.totalDespesas)}</span>
        </div>
        <div className={`cartao-resumo ${saldoNegativo ? 'saldo-negativo' : 'saldo-positivo'}`}>
          <span className="rotulo">Saldo</span>
          <span className="valor">{formatarMoeda(resumo.saldo)}</span>
          {saldoNegativo && <span className="situacao">Saldo negativo</span>}
        </div>
      </div>
    </section>
  )
}
