import { formatarMoeda, nomeCurtoDoMes, nomeDoMes } from '../../utils/formatadores'

const LARGURA = 600
const ALTURA = 220
const MARGEM_INFERIOR = 24
const AREA = ALTURA - MARGEM_INFERIOR - 10
const LARGURA_GRUPO = LARGURA / 6
const LARGURA_BARRA = 26

function descricao(meses) {
  const primeiro = meses[0].mes
  const ultimo = meses[meses.length - 1].mes
  const mesmoAno = primeiro.slice(0, 4) === ultimo.slice(0, 4)
  const inicio = mesmoAno ? nomeDoMes(primeiro).replace(/ de \d{4}$/, '') : nomeDoMes(primeiro)
  return `Evolução de ${inicio} a ${nomeDoMes(ultimo)}`
}

/**
 * Evolução dos últimos 6 meses (FR-006) em SVG próprio, sem biblioteca de gráficos (research R8).
 * O gráfico mostra as proporções; a tabela, sempre visível, traz os valores exatos e o saldo
 * (FR-011, FR-013) — rótulos de valor no gráfico se sobreporiam com valores grandes.
 */
export function GraficoEvolucao({ evolucao }) {
  const { meses } = evolucao
  const maior = Math.max(1, ...meses.flatMap((m) => [Number(m.receitas), Number(m.despesas)]))
  const altura = (valor) => (Number(valor) / maior) * AREA

  return (
    <div className="evolucao">
      <div className="grafico-evolucao">
        <svg viewBox={`0 0 ${LARGURA} ${ALTURA}`} role="img" aria-label={descricao(meses)}>
          {meses.map((m, i) => {
            const x = i * LARGURA_GRUPO + (LARGURA_GRUPO - 2 * LARGURA_BARRA - 4) / 2
            const base = ALTURA - MARGEM_INFERIOR
            return (
              <g key={m.mes}>
                <rect
                  className="barra-receita"
                  x={x}
                  y={base - altura(m.receitas)}
                  width={LARGURA_BARRA}
                  height={altura(m.receitas)}
                />
                <rect
                  className="barra-despesa"
                  x={x + LARGURA_BARRA + 4}
                  y={base - altura(m.despesas)}
                  width={LARGURA_BARRA}
                  height={altura(m.despesas)}
                />
                <text
                  x={i * LARGURA_GRUPO + LARGURA_GRUPO / 2}
                  y={base + 16}
                  textAnchor="middle"
                  className="rotulo-eixo"
                >
                  {nomeCurtoDoMes(m.mes)}
                </text>
              </g>
            )
          })}
        </svg>
        <p className="legenda-grafico">
          <span className="marcador marcador-receita" aria-hidden="true" /> <span>Receitas</span>{' '}
          <span className="marcador marcador-despesa" aria-hidden="true" /> <span>Despesas</span>{' '}
          <span className="dica">(valores exatos e saldo na tabela abaixo)</span>
        </p>
      </div>

      <div className="tabela-rolavel">
        <table className="tabela-dados tabela-evolucao" aria-label="Evolução mensal">
          <thead>
            <tr>
              <th scope="col">Mês</th>
              <th scope="col" className="numero">
                Receitas
              </th>
              <th scope="col" className="numero">
                Despesas
              </th>
              <th scope="col" className="numero">
                Saldo
              </th>
            </tr>
          </thead>
          <tbody>
            {meses.map((m) => (
              <tr key={m.mes}>
                <th scope="row">{nomeCurtoDoMes(m.mes)}</th>
                <td className="numero">{formatarMoeda(m.receitas)}</td>
                <td className="numero">{formatarMoeda(m.despesas)}</td>
                <td className="numero">{formatarMoeda(m.saldo)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}
