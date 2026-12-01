import { useState } from 'react'
import { formatarData, formatarDiferenca, formatarMoeda, formatarPercentual } from '../../utils/formatadores'

const LARGURA = 600
const ALTURA = 220
const TOPO = 12
const BASE = ALTURA - 28
const LARGURA_COLUNA = 46

function periodo({ dataInicio, dataFim }) {
  return `${formatarData(dataInicio)} a ${formatarData(dataFim)}`
}

function variacao(percentual) {
  if (percentual == null) return 'sem base de comparação'
  return `${Number(percentual) > 0 ? '+' : ''}${formatarPercentual(percentual)}`
}

function indicadores(comparacao, tipo) {
  const { analisado, referencia } = comparacao
  return [
    tipo !== 'DESPESA' && {
      nome: 'Receitas',
      analisado: analisado.totalReceitas,
      referencia: referencia.totalReceitas,
      diferenca: comparacao.receitas,
    },
    tipo !== 'RECEITA' && {
      nome: 'Despesas',
      analisado: analisado.totalDespesas,
      referencia: referencia.totalDespesas,
      diferenca: comparacao.despesas,
    },
    { nome: 'Saldo', analisado: analisado.saldo, referencia: referencia.saldo, diferenca: comparacao.saldo },
  ].filter(Boolean)
}

/** Colunas agrupadas analisado × referência, com linha do zero para saldos negativos (FR-022). */
function GraficoComparacao({ linhas, descricao }) {
  const valores = linhas.flatMap((l) => [Number(l.analisado), Number(l.referencia)])
  const maiorPositivo = Math.max(0, ...valores)
  const maiorNegativo = Math.max(0, ...valores.map((v) => -v))
  const amplitude = maiorPositivo + maiorNegativo || 1
  const escala = (BASE - TOPO) / amplitude
  const zero = TOPO + maiorPositivo * escala
  const larguraGrupo = LARGURA / linhas.length

  return (
    <svg viewBox={`0 0 ${LARGURA} ${ALTURA}`} role="img" aria-label={descricao}>
      {linhas.map((linha, i) => {
        const centro = larguraGrupo * i + larguraGrupo / 2
        return (
          <g key={linha.nome}>
            {[linha.analisado, linha.referencia].map((valor, c) => {
              const numero = Number(valor)
              const altura = Math.max(Math.abs(numero) * escala, 0.5)
              return (
                <rect
                  key={c}
                  className={c === 0 ? 'barra-analisado' : 'barra-referencia'}
                  x={c === 0 ? centro - LARGURA_COLUNA - 3 : centro + 3}
                  y={numero < 0 ? zero : zero - altura}
                  width={LARGURA_COLUNA}
                  height={altura}
                />
              )
            })}
            <text x={centro} y={ALTURA - 8} textAnchor="middle" className="rotulo-eixo">
              {linha.nome}
            </text>
          </g>
        )
      })}
      <line x1="0" x2={LARGURA} y1={zero} y2={zero} className="linha-zero" />
    </svg>
  )
}

/**
 * Comparação entre o período analisado e o de referência (RF05). A referência vem preenchida com a
 * devolvida pela API (sugestão: período anterior de mesma duração) e pode ser alterada (FR-014).
 */
export function ComparacaoPeriodos({ comparacao, tipo, onMudarReferencia }) {
  const [inicio, setInicio] = useState(comparacao.referencia.dataInicio)
  const [fim, setFim] = useState(comparacao.referencia.dataFim)
  const linhas = indicadores(comparacao, tipo)
  const titulo = `${periodo(comparacao.analisado)} comparado com ${periodo(comparacao.referencia)}`

  function aplicar(evento) {
    evento.preventDefault()
    if (inicio && fim) onMudarReferencia({ referenciaInicio: inicio, referenciaFim: fim })
  }

  return (
    <div className="comparacao">
      <form className="filtros referencia" aria-label="Período de referência" onSubmit={aplicar}>
        <div className="campo">
          <label htmlFor="referencia-de">Referência de</label>
          <input id="referencia-de" type="date" value={inicio} onChange={(e) => setInicio(e.target.value)} />
        </div>
        <div className="campo">
          <label htmlFor="referencia-ate">Até</label>
          <input id="referencia-ate" type="date" value={fim} onChange={(e) => setFim(e.target.value)} />
        </div>
        <button type="submit">Comparar</button>
        <button type="button" className="botao-secundario" onClick={() => onMudarReferencia(null)}>
          Usar período anterior
        </button>
      </form>

      <p className="legenda-periodo">{titulo}</p>
      <div className="grafico-evolucao">
        <GraficoComparacao linhas={linhas} descricao={`Comparação: ${titulo}`} />
        <p className="legenda-grafico">
          <span className="marcador marcador-analisado" aria-hidden="true" /> <span>Período analisado</span>{' '}
          <span className="marcador marcador-referencia" aria-hidden="true" /> <span>Referência</span>{' '}
          <span className="dica">(valores exatos na tabela abaixo)</span>
        </p>
      </div>

      <div className="tabela-rolavel">
        <table className="tabela-dados" aria-label="Tabela da comparação">
          <thead>
            <tr>
              <th scope="col">Indicador</th>
              <th scope="col" className="numero">
                Analisado
              </th>
              <th scope="col" className="numero">
                Referência
              </th>
              <th scope="col" className="numero">
                Diferença
              </th>
              <th scope="col" className="numero">
                Variação
              </th>
            </tr>
          </thead>
          <tbody>
            {linhas.map((linha) => (
              <tr key={linha.nome}>
                <th scope="row">{linha.nome}</th>
                <td className="numero">{formatarMoeda(linha.analisado)}</td>
                <td className="numero">{formatarMoeda(linha.referencia)}</td>
                <td className="numero">{formatarDiferenca(linha.diferenca.absoluta)}</td>
                <td className="numero">{variacao(linha.diferenca.percentual)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}
