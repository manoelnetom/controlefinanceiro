import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { categoriaApi } from '../api/categoriaApi'
import { extrairProblema } from '../api/http'
import { CategoriaForm, type DadosCategoriaForm } from '../components/CategoriaForm'
import { Mensagem } from '../components/Mensagem'
import { ROTULO_TIPO, type Categoria } from '../types/categoria'
import type { Problema } from '../types/problema'

/** Cadastro (/categorias/nova) e edição (/categorias/:id/editar) de categorias. */
export function CategoriaFormPage() {
  const { id } = useParams()
  return id ? <EdicaoCategoria id={Number(id)} /> : <CadastroCategoria />
}

function VoltarParaCategorias() {
  return (
    <p>
      <Link to="/categorias">Voltar para categorias</Link>
    </p>
  )
}

function CadastroCategoria() {
  const [problema, setProblema] = useState<Problema | null>(null)
  const [enviando, setEnviando] = useState(false)
  const [criada, setCriada] = useState<Categoria | null>(null)
  const [versaoFormulario, setVersaoFormulario] = useState(0)

  async function cadastrar(dados: DadosCategoriaForm) {
    setEnviando(true)
    setProblema(null)
    try {
      setCriada(await categoriaApi.criar(dados))
    } catch (erro) {
      setProblema(extrairProblema(erro))
    } finally {
      setEnviando(false)
    }
  }

  function cadastrarOutra() {
    setCriada(null)
    setVersaoFormulario((versao) => versao + 1)
  }

  if (criada) {
    return (
      <section>
        <h1>Nova categoria</h1>
        <Mensagem tipo="sucesso">Categoria cadastrada com sucesso.</Mensagem>
        <dl className="item-categoria">
          <dt>Nome</dt>
          <dd className="nome">{criada.nome}</dd>
          <dt>Tipo</dt>
          <dd>
            <span className={`badge badge-${criada.tipo.toLowerCase()}`}>{ROTULO_TIPO[criada.tipo]}</span>
          </dd>
          <dt>Descrição</dt>
          <dd className="descricao">{criada.descricao ?? '—'}</dd>
        </dl>
        <div className="barra-acoes">
          <button type="button" onClick={cadastrarOutra}>
            Cadastrar outra
          </button>
          <Link to="/categorias" className="botao botao-secundario">
            Ver categorias
          </Link>
        </div>
      </section>
    )
  }

  return (
    <section>
      <h1>Nova categoria</h1>
      <CategoriaForm key={versaoFormulario} onSubmit={cadastrar} problema={problema} enviando={enviando} />
      <VoltarParaCategorias />
    </section>
  )
}

function EdicaoCategoria({ id }: { id: number }) {
  const navigate = useNavigate()
  const [categoria, setCategoria] = useState<Categoria | null>(null)
  const [erroCarga, setErroCarga] = useState<Problema | null>(null)
  const [problema, setProblema] = useState<Problema | null>(null)
  const [enviando, setEnviando] = useState(false)

  useEffect(() => {
    let ativo = true
    categoriaApi
      .buscarPorId(id)
      .then((dados) => {
        if (ativo) setCategoria(dados)
      })
      .catch((erro: unknown) => {
        if (ativo) setErroCarga(extrairProblema(erro))
      })
    return () => {
      ativo = false
    }
  }, [id])

  async function salvar(dados: DadosCategoriaForm) {
    setEnviando(true)
    setProblema(null)
    try {
      await categoriaApi.alterar(id, { nome: dados.nome, descricao: dados.descricao })
      navigate('/categorias', { state: { mensagem: 'Categoria atualizada com sucesso.' } })
    } catch (erro) {
      setProblema(extrairProblema(erro))
      setEnviando(false)
    }
  }

  if (erroCarga) {
    return (
      <section>
        <h1>{erroCarga.status === 404 ? 'Categoria não encontrada' : 'Não foi possível carregar a categoria'}</h1>
        <Mensagem tipo="erro">{erroCarga.detail}</Mensagem>
        <VoltarParaCategorias />
      </section>
    )
  }

  if (!categoria) {
    return <p>Carregando...</p>
  }

  return (
    <section>
      <h1>Editar categoria</h1>
      <CategoriaForm
        valoresIniciais={categoria}
        tipoSomenteLeitura
        onSubmit={salvar}
        problema={problema}
        enviando={enviando}
      />
      <VoltarParaCategorias />
    </section>
  )
}
