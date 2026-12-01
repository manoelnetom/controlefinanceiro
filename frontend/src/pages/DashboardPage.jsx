import { useSearchParams } from 'react-router'
import { dashboardApi } from '../api/dashboardApi'
import { movimentacaoApi } from '../api/movimentacaoApi'
import { DespesasPorCategoria } from '../components/dashboard/DespesasPorCategoria'
import { GraficoEvolucao } from '../components/dashboard/GraficoEvolucao'
import { IndicadoresMes } from '../components/dashboard/IndicadoresMes'
import { SeletorDeMes } from '../components/dashboard/SeletorDeMes'
import { UltimasMovimentacoes } from '../components/dashboard/UltimasMovimentacoes'
import { Mensagem } from '../components/Mensagem'
import { useBlocoDoDashboard } from '../hooks/useBlocoDoDashboard'
import { nomeDoMes } from '../utils/formatadores'
import { mesCorrenteIso, mesValido, periodoDoMes } from '../utils/meses'

/** Mês da URL (?mes=AAAA-MM); ausente ou inválido → mês corrente, sem reescrever a URL (FR-005). */
function lerMes(parametros) {
  const mes = parametros.get('mes')
  return mesValido(mes) ? mes : mesCorrenteIso()
}

/** Bloco com título, carregamento e erro próprios (FR-017). */
function Bloco({ titulo, bloco, children }) {
  return (
    <section className="bloco-dashboard" aria-label={titulo}>
      <h2>{titulo}</h2>
      {bloco.erro ? (
        <Mensagem tipo="erro">{bloco.erro}</Mensagem>
      ) : bloco.carregando || !bloco.dados ? (
        <p>Carregando...</p>
      ) : (
        children(bloco.dados)
      )}
    </section>
  )
}

/** Dashboard do mês: cada bloco carrega e falha de forma independente (FR-017). */
export function DashboardPage() {
  const [parametros, setParametros] = useSearchParams()
  const mes = lerMes(parametros)
  const indicadores = useBlocoDoDashboard(() => dashboardApi.indicadores(mes), mes)
  const evolucao = useBlocoDoDashboard(() => dashboardApi.evolucao(mes), mes)
  const composicao = useBlocoDoDashboard(() => dashboardApi.despesasPorCategoria(mes), mes)
  const ultimas = useBlocoDoDashboard(() => movimentacaoApi.listar({ ...periodoDoMes(mes), limite: 5 }), mes)

  return (
    <section>
      <div className="dashboard-cabecalho">
        <div>
          <h1>Dashboard</h1>
          <p className="legenda-periodo">{nomeDoMes(mes)}</p>
        </div>
        <SeletorDeMes mes={mes} onChange={(novoMes) => setParametros({ mes: novoMes })} />
      </div>

      <section aria-label="Indicadores">
        <IndicadoresMes
          mes={mes}
          indicadores={indicadores.dados}
          carregando={indicadores.carregando}
          erro={indicadores.erro}
        />
      </section>

      <div className="grade-dashboard">
        <Bloco titulo="Evolução dos últimos 6 meses" bloco={evolucao}>
          {(dados) => <GraficoEvolucao evolucao={dados} />}
        </Bloco>
        <Bloco titulo="Despesas por categoria" bloco={composicao}>
          {(dados) => <DespesasPorCategoria mes={mes} composicao={dados} />}
        </Bloco>
      </div>

      <Bloco titulo="Últimas movimentações" bloco={ultimas}>
        {(dados) => <UltimasMovimentacoes mes={mes} movimentacoes={dados} />}
      </Bloco>
    </section>
  )
}
