import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation, useSearchParams } from 'react-router'
import { categoriaApi } from '../api/categoriaApi'
import { extrairProblema } from '../api/http'
import { movimentacaoApi } from '../api/movimentacaoApi'
import { ConfirmacaoDialog } from '../components/ConfirmacaoDialog'
import { FiltrosMovimentacao } from '../components/FiltrosMovimentacao'
import { Mensagem } from '../components/Mensagem'
import { MovimentacaoLista } from '../components/MovimentacaoLista'
import { ResumoFinanceiro } from '../components/ResumoFinanceiro'
import { formatarMoeda, mesCorrente } from '../utils/formatadores'

/**
 * Lê os filtros da URL (FR-023). Sem nenhum parâmetro, aplica o mês corrente (Clarification Q2);
 * `periodo=todos` indica que o usuário escolheu ver todo o histórico.
 */
function lerFiltros(parametros) {
  const semParametros = [...parametros.keys()].length === 0
  const mes = mesCorrente()
  return {
    tipo: parametros.get('tipo') ?? '',
    categoriaId: parametros.get('categoriaId') ?? '',
    dataInicio: semParametros ? mes.dataInicio : (parametros.get('dataInicio') ?? ''),
    dataFim: semParametros ? mes.dataFim : (parametros.get('dataFim') ?? ''),
  }
}

function paraParametros(filtros) {
  const parametros = Object.fromEntries(Object.entries(filtros).filter(([, valor]) => valor !== ''))
  if (!filtros.dataInicio && !filtros.dataFim) parametros.periodo = 'todos'
  return parametros
}

export function MovimentacoesPage() {
  const [parametros, setParametros] = useSearchParams()
  const location = useLocation()
  const filtros = lerFiltros(parametros)
  const chave = JSON.stringify(filtros)
  // Incrementada após uma exclusão para recarregar lista e resumo (FR-016).
  const [versao, setVersao] = useState(0)
  const chaveLista = `${chave}#${versao}`

  const [categorias, setCategorias] = useState([])
  const [resultado, setResultado] = useState(null)
  const carregando = resultado?.chave !== chaveLista
  const movimentacoes = resultado?.movimentacoes ?? []
  const erroCarga = carregando ? null : (resultado?.erro ?? null)
  const mensagemNavegacao = location.state?.mensagem
  const [aviso, setAviso] = useState(mensagemNavegacao ? { tipo: 'sucesso', texto: mensagemNavegacao } : null)
  const [emExclusao, setEmExclusao] = useState(null)
  const [excluindo, setExcluindo] = useState(false)

  // O resumo depende apenas do período (Clarification Q1).
  const periodo = JSON.stringify({ dataInicio: filtros.dataInicio, dataFim: filtros.dataFim })
  const chaveResumo = `${periodo}#${versao}`
  const [resumo, setResumo] = useState(null)
  const carregandoResumo = resumo?.chave !== chaveResumo

  useEffect(() => {
    categoriaApi
      .listar()
      .then(setCategorias)
      .catch(() => setCategorias([]))
  }, [])

  useEffect(() => {
    let ativo = true
    movimentacaoApi
      .listar(JSON.parse(chave))
      .then((dados) => {
        if (ativo) setResultado({ chave: chaveLista, movimentacoes: dados, erro: null })
      })
      .catch((falha) => {
        if (ativo) setResultado({ chave: chaveLista, movimentacoes: [], erro: extrairProblema(falha).detail })
      })
    return () => {
      ativo = false
    }
  }, [chave, chaveLista])

  useEffect(() => {
    let ativo = true
    movimentacaoApi
      .resumo(JSON.parse(periodo))
      .then((dados) => {
        if (ativo) setResumo({ chave: chaveResumo, dados, erro: null })
      })
      .catch((falha) => {
        if (ativo) setResumo({ chave: chaveResumo, dados: null, erro: extrairProblema(falha).detail })
      })
    return () => {
      ativo = false
    }
  }, [periodo, chaveResumo])

  function alterarFiltros(alteracao) {
    setParametros(paraParametros({ ...filtros, ...alteracao }))
  }

  const cancelarExclusao = useCallback(() => setEmExclusao(null), [setEmExclusao])

  async function confirmarExclusao() {
    if (!emExclusao) return
    setExcluindo(true)
    try {
      await movimentacaoApi.excluir(emExclusao.id)
      setAviso({ tipo: 'sucesso', texto: 'Movimentação excluída com sucesso.' })
      setVersao((atual) => atual + 1)
    } catch (falha) {
      setAviso({ tipo: 'erro', texto: extrairProblema(falha).detail })
    } finally {
      setExcluindo(false)
      setEmExclusao(null)
    }
  }

  return (
    <section>
      <div className="barra-acoes">
        <h1>Movimentações</h1>
        <Link to="/movimentacoes/nova" state={{ voltarPara: location.search }} className="botao">
          Nova movimentação
        </Link>
      </div>

      {aviso && <Mensagem tipo={aviso.tipo}>{aviso.texto}</Mensagem>}

      <ResumoFinanceiro
        resumo={resumo?.dados}
        carregando={carregandoResumo}
        erro={carregandoResumo ? null : resumo?.erro}
      />

      <FiltrosMovimentacao
        filtros={filtros}
        categorias={categorias}
        onChange={alterarFiltros}
        onTodoPeriodo={() => alterarFiltros({ dataInicio: '', dataFim: '' })}
        onLimpar={() => setParametros({})}
      />

      {erroCarga && <Mensagem tipo="erro">{erroCarga}</Mensagem>}

      {carregando ? (
        <p>Carregando...</p>
      ) : (
        !erroCarga &&
        (movimentacoes.length === 0 ? (
          <p>Nenhuma movimentação encontrada.</p>
        ) : (
          <MovimentacaoLista movimentacoes={movimentacoes} voltarPara={location.search} onExcluir={setEmExclusao} />
        ))
      )}

      {emExclusao && (
        <ConfirmacaoDialog
          titulo="Excluir movimentação"
          mensagem={`Deseja excluir a movimentação "${emExclusao.descricao}" de ${formatarMoeda(emExclusao.valor)}?`}
          onConfirmar={confirmarExclusao}
          onCancelar={cancelarExclusao}
          processando={excluindo}
        />
      )}
    </section>
  )
}
