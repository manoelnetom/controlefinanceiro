import { Link } from 'react-router'
import { formatarMoeda, nomeDoMes } from '../../utils/formatadores'
import { mesAnterior } from '../../utils/meses'
import { Mensagem } from '../Mensagem'
import { Variacao } from './Variacao'

/** Indicadores do mês: receitas, despesas e saldo com comparação ao mês anterior (US1). */
export function IndicadoresMes({ mes, indicadores, carregando = false, erro }) {
  if (erro) return <Mensagem tipo="erro">{erro}</Mensagem>
  if (carregando || !indicadores) return <p>Carregando indicadores...</p>

  const { receitas, despesas, saldo } = indicadores
  const anterior = mesAnterior(mes)
  const semMovimentacoes = Number(receitas.atual) === 0 && Number(despesas.atual) === 0
  const saldoNegativo = Number(saldo.atual) < 0

  return (
    <section aria-label="Indicadores do mês">
      <div className="resumo indicadores-mes">
        <div className="cartao-resumo">
          <span className="rotulo">Receitas</span>
          <span className="valor valor-receita">{formatarMoeda(receitas.atual)}</span>
          <Variacao {...receitas} percentual={receitas.variacaoPercentual} mesAnterior={anterior} />
        </div>
        <div className="cartao-resumo">
          <span className="rotulo">Despesas</span>
          <span className="valor valor-despesa">{formatarMoeda(despesas.atual)}</span>
          <Variacao {...despesas} percentual={despesas.variacaoPercentual} mesAnterior={anterior} />
        </div>
        <div className={`cartao-resumo ${saldoNegativo ? 'saldo-negativo' : 'saldo-positivo'}`}>
          <span className="rotulo">Saldo</span>
          <span className="valor">{formatarMoeda(saldo.atual)}</span>
          {saldoNegativo && <span className="situacao">Saldo negativo</span>}
          <Variacao
            diferenca={saldo.diferenca}
            tendencia={saldo.tendencia}
            favoravel={saldo.favoravel}
            mesAnterior={anterior}
          />
        </div>
      </div>
      {semMovimentacoes && (
        <p className="dica">
          Nenhuma movimentação em {nomeDoMes(mes)}. <Link to="/movimentacoes/nova">Registrar movimentação</Link>
        </p>
      )}
    </section>
  )
}
