import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { extrairProblema } from '../api/http'
import { movimentacaoApi } from '../api/movimentacaoApi'
import { Mensagem } from '../components/Mensagem'
import { MovimentacaoForm } from '../components/MovimentacaoForm'
import { ROTULO_TIPO } from '../constants/tipoMovimentacao'
import { formatarData, formatarMoeda } from '../utils/formatadores'

/** Endereço da listagem preservando os filtros de onde o usuário veio. */
function useEnderecoDaListagem() {
  const location = useLocation()
  return `/movimentacoes${location.state?.voltarPara ?? ''}`
}

/** Registro (/movimentacoes/nova) e edição (/movimentacoes/:id/editar) de movimentações. */
export function MovimentacaoFormPage() {
  const { id } = useParams()
  return id ? <EdicaoMovimentacao id={Number(id)} /> : <RegistroMovimentacao />
}

function VoltarParaMovimentacoes() {
  const enderecoDaListagem = useEnderecoDaListagem()
  return (
    <p>
      <Link to={enderecoDaListagem}>Voltar para movimentações</Link>
    </p>
  )
}

function RegistroMovimentacao() {
  const enderecoDaListagem = useEnderecoDaListagem()
  const [problema, setProblema] = useState(null)
  const [enviando, setEnviando] = useState(false)
  const [criada, setCriada] = useState(null)
  const [versaoFormulario, setVersaoFormulario] = useState(0)

  async function registrar(dados) {
    setEnviando(true)
    setProblema(null)
    try {
      setCriada(await movimentacaoApi.criar(dados))
    } catch (erro) {
      setProblema(extrairProblema(erro))
    } finally {
      setEnviando(false)
    }
  }

  function registrarOutra() {
    setCriada(null)
    setVersaoFormulario((versao) => versao + 1)
  }

  if (criada) {
    return (
      <section>
        <h1>Nova movimentação</h1>
        <Mensagem tipo="sucesso">Movimentação registrada com sucesso.</Mensagem>
        <dl className="item-movimentacao">
          <dt>Data</dt>
          <dd>{formatarData(criada.data)}</dd>
          <dt>Descrição</dt>
          <dd className="descricao">{criada.descricao}</dd>
          <dt>Categoria</dt>
          <dd>{criada.categoriaNome}</dd>
          <dt>Tipo</dt>
          <dd>
            <span className={`badge badge-${criada.tipo.toLowerCase()}`}>{ROTULO_TIPO[criada.tipo]}</span>
          </dd>
          <dt>Valor</dt>
          <dd className={criada.tipo === 'RECEITA' ? 'valor-receita' : 'valor-despesa'}>
            {formatarMoeda(criada.valor)}
          </dd>
        </dl>
        <div className="barra-acoes">
          <button type="button" onClick={registrarOutra}>
            Registrar outra
          </button>
          <Link to={enderecoDaListagem} className="botao botao-secundario">
            Ver movimentações
          </Link>
        </div>
      </section>
    )
  }

  return (
    <section>
      <h1>Nova movimentação</h1>
      <MovimentacaoForm key={versaoFormulario} onSubmit={registrar} problema={problema} enviando={enviando} />
      <VoltarParaMovimentacoes />
    </section>
  )
}

function EdicaoMovimentacao({ id }) {
  const navigate = useNavigate()
  const enderecoDaListagem = useEnderecoDaListagem()
  const [movimentacao, setMovimentacao] = useState(null)
  const [erroCarga, setErroCarga] = useState(null)
  const [problema, setProblema] = useState(null)
  const [enviando, setEnviando] = useState(false)

  useEffect(() => {
    let ativo = true
    movimentacaoApi
      .buscarPorId(id)
      .then((dados) => {
        if (ativo) setMovimentacao(dados)
      })
      .catch((erro) => {
        if (ativo) setErroCarga(extrairProblema(erro))
      })
    return () => {
      ativo = false
    }
  }, [id])

  async function salvar(dados) {
    setEnviando(true)
    setProblema(null)
    try {
      await movimentacaoApi.alterar(id, dados)
      navigate(enderecoDaListagem, { state: { mensagem: 'Movimentação atualizada com sucesso.' } })
    } catch (erro) {
      setProblema(extrairProblema(erro))
      setEnviando(false)
    }
  }

  if (erroCarga) {
    return (
      <section>
        <h1>
          {erroCarga.status === 404 ? 'Movimentação não encontrada' : 'Não foi possível carregar a movimentação'}
        </h1>
        <Mensagem tipo="erro">{erroCarga.detail}</Mensagem>
        <VoltarParaMovimentacoes />
      </section>
    )
  }

  if (!movimentacao) {
    return <p>Carregando...</p>
  }

  return (
    <section>
      <h1>Editar movimentação</h1>
      <MovimentacaoForm valoresIniciais={movimentacao} onSubmit={salvar} problema={problema} enviando={enviando} />
      <VoltarParaMovimentacoes />
    </section>
  )
}
