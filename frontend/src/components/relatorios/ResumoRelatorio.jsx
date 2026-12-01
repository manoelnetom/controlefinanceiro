import { formatarMoeda } from '../../utils/formatadores'

function Cartao({ rotulo, children, className = '' }) {
  return (
    <div className={`cartao-resumo ${className}`.trim()}>
      <span className="rotulo">{rotulo}</span>
      {children}
    </div>
  )
}

/**
 * Cinco indicadores do período (RF02). Com filtro de tipo, os cartões do outro tipo não aparecem
 * (Clarification Q1); saldo negativo destacado por cor, sinal e texto (FR-023).
 */
export function ResumoRelatorio({ resumo }) {
  const mostrarReceitas = resumo.tipo !== 'DESPESA'
  const mostrarDespesas = resumo.tipo !== 'RECEITA'
  const saldoNegativo = Number(resumo.saldo) < 0
  const vazio = resumo.quantidadeReceitas + resumo.quantidadeDespesas === 0

  return (
    <>
      <div className="resumo resumo-relatorio">
        {mostrarReceitas && (
          <Cartao rotulo="Receitas">
            <span className="valor valor-receita">{formatarMoeda(resumo.totalReceitas)}</span>
          </Cartao>
        )}
        {mostrarDespesas && (
          <Cartao rotulo="Despesas">
            <span className="valor valor-despesa">{formatarMoeda(resumo.totalDespesas)}</span>
          </Cartao>
        )}
        <Cartao rotulo="Saldo" className={saldoNegativo ? 'saldo-negativo' : 'saldo-positivo'}>
          <span className="valor">{formatarMoeda(resumo.saldo)}</span>
          {saldoNegativo && <span className="situacao">Saldo negativo</span>}
        </Cartao>
        {mostrarReceitas && (
          <Cartao rotulo="Quantidade de receitas">
            <span className="valor">{resumo.quantidadeReceitas}</span>
          </Cartao>
        )}
        {mostrarDespesas && (
          <Cartao rotulo="Quantidade de despesas">
            <span className="valor">{resumo.quantidadeDespesas}</span>
          </Cartao>
        )}
      </div>
      {vazio && <p>Nenhuma movimentação no período.</p>}
    </>
  )
}
