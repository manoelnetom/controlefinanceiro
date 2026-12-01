import { useSearchParams } from 'react-router'
import { relatorioApi } from '../api/relatorioApi'
import { Bloco } from '../components/Bloco'
import { CategoriasRelatorio } from '../components/relatorios/CategoriasRelatorio'
import { ComparacaoPeriodos } from '../components/relatorios/ComparacaoPeriodos'
import { DetalhamentoRelatorio } from '../components/relatorios/DetalhamentoRelatorio'
import { ExportacaoRelatorio } from '../components/relatorios/ExportacaoRelatorio'
import { FiltrosRelatorio } from '../components/relatorios/FiltrosRelatorio'
import { ResumoRelatorio } from '../components/relatorios/ResumoRelatorio'
import { useBlocoDoDashboard } from '../hooks/useBlocoDoDashboard'
import { formatarData } from '../utils/formatadores'
import { dataValida, esteMes } from '../utils/periodos'

const TIPOS = ['RECEITA', 'DESPESA']

/** Estado do relatório na URL (FR-021); sem período → mês corrente, sem reescrever a URL (FR-003). */
function lerEstado(parametros) {
  const padrao = esteMes()
  const dataInicio = parametros.get('dataInicio')
  const dataFim = parametros.get('dataFim')
  const periodoValido = dataValida(dataInicio) && dataValida(dataFim)
  const tipo = parametros.get('tipo')
  const categoriaId = parametros.get('categoriaId')
  const referenciaInicio = parametros.get('referenciaInicio')
  const referenciaFim = parametros.get('referenciaFim')
  const pagina = Number(parametros.get('pagina'))
  return {
    filtros: {
      dataInicio: periodoValido ? dataInicio : padrao.dataInicio,
      dataFim: periodoValido ? dataFim : padrao.dataFim,
      tipo: TIPOS.includes(tipo) ? tipo : '',
      categoriaId: /^\d+$/.test(categoriaId ?? '') ? categoriaId : '',
    },
    referencia: dataValida(referenciaInicio) && dataValida(referenciaFim) ? { referenciaInicio, referenciaFim } : null,
    pagina: Number.isInteger(pagina) && pagina > 0 ? pagina : 0,
  }
}

function paraParametros({ filtros, referencia, pagina }) {
  const valores = { ...filtros, ...(referencia ?? {}), pagina: pagina > 0 ? String(pagina) : '' }
  return Object.fromEntries(Object.entries(valores).filter(([, valor]) => valor))
}

/**
 * Relatórios financeiros (004): filtros e atalhos, resumo, categorias, comparação e detalhamento,
 * cada seção carregando e falhando de forma independente; estado inteiro na URL.
 */
export function RelatoriosPage() {
  const [parametros, setParametros] = useSearchParams()
  const estado = lerEstado(parametros)
  const { filtros, referencia, pagina } = estado
  const chave = JSON.stringify(filtros)

  const resumo = useBlocoDoDashboard(() => relatorioApi.resumo(filtros), chave)
  const categorias = useBlocoDoDashboard(() => relatorioApi.categorias(filtros), chave)
  const comparacao = useBlocoDoDashboard(
    () => relatorioApi.comparacao(filtros, referencia ?? {}),
    JSON.stringify([filtros, referencia]),
  )
  const detalhamento = useBlocoDoDashboard(
    () => relatorioApi.movimentacoes(filtros, pagina),
    JSON.stringify([filtros, pagina]),
  )

  /** Filtros mudaram: volta à primeira página; período novo descarta a referência escolhida. */
  function mudarFiltros(mudancas) {
    const novoPeriodo = 'dataInicio' in mudancas || 'dataFim' in mudancas
    setParametros(
      paraParametros({ filtros: { ...filtros, ...mudancas }, referencia: novoPeriodo ? null : referencia, pagina: 0 }),
    )
  }

  const referenciaExibida = comparacao.dados
    ? { referenciaInicio: comparacao.dados.referencia.dataInicio, referenciaFim: comparacao.dados.referencia.dataFim }
    : referencia

  return (
    <section className="relatorios">
      <div className="dashboard-cabecalho">
        <div>
          <h1>Relatórios</h1>
          <p className="legenda-periodo">
            {formatarData(filtros.dataInicio)} a {formatarData(filtros.dataFim)}
          </p>
        </div>
        <ExportacaoRelatorio filtros={filtros} referencia={referenciaExibida} />
      </div>

      <FiltrosRelatorio filtros={filtros} onChange={mudarFiltros} />

      <Bloco titulo="Resumo do período" bloco={resumo}>
        {(dados) => <ResumoRelatorio resumo={dados} />}
      </Bloco>

      <Bloco titulo="Por categoria" bloco={categorias}>
        {(dados) => (
          <CategoriasRelatorio
            categorias={dados}
            tipo={filtros.tipo}
            onSelecionarCategoria={(id) => mudarFiltros({ categoriaId: String(id) })}
          />
        )}
      </Bloco>

      <Bloco titulo="Comparação entre períodos" bloco={comparacao}>
        {(dados) => (
          <ComparacaoPeriodos
            key={`${dados.referencia.dataInicio}_${dados.referencia.dataFim}`}
            comparacao={dados}
            tipo={filtros.tipo}
            onMudarReferencia={(novaReferencia) =>
              setParametros(paraParametros({ filtros, referencia: novaReferencia, pagina }))
            }
          />
        )}
      </Bloco>

      <Bloco titulo="Movimentações" bloco={detalhamento}>
        {(dados) => (
          <DetalhamentoRelatorio
            pagina={dados}
            onMudarPagina={(novaPagina) => setParametros(paraParametros({ ...estado, pagina: novaPagina }))}
          />
        )}
      </Bloco>
    </section>
  )
}
