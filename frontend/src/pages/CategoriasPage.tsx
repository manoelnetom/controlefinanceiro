import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation, useSearchParams } from 'react-router'
import { categoriaApi } from '../api/categoriaApi'
import { extrairProblema } from '../api/http'
import { CategoriaLista } from '../components/CategoriaLista'
import { ConfirmacaoDialog } from '../components/ConfirmacaoDialog'
import { FiltroTipo } from '../components/FiltroTipo'
import { Mensagem } from '../components/Mensagem'
import { TIPOS_MOVIMENTACAO, type Categoria, type TipoMovimentacao } from '../types/categoria'

interface ResultadoCarga {
  chave: string
  categorias: Categoria[]
  erro: string | null
}

interface Aviso {
  tipo: 'sucesso' | 'erro'
  texto: string
}

function lerTipo(valor: string | null): TipoMovimentacao | undefined {
  return TIPOS_MOVIMENTACAO.find((tipo) => tipo === valor)
}

export function CategoriasPage() {
  const [parametros, setParametros] = useSearchParams()
  const location = useLocation()
  const tipo = lerTipo(parametros.get('tipo'))

  const chave = tipo ?? 'TODAS'
  const [resultado, setResultado] = useState<ResultadoCarga | null>(null)
  const carregando = resultado?.chave !== chave
  const categorias = resultado?.categorias ?? []
  const erroCarga = carregando ? null : (resultado?.erro ?? null)
  const mensagemNavegacao = (location.state as { mensagem?: string } | null)?.mensagem
  const [aviso, setAviso] = useState<Aviso | null>(
    mensagemNavegacao ? { tipo: 'sucesso', texto: mensagemNavegacao } : null,
  )
  const [emExclusao, setEmExclusao] = useState<Categoria | null>(null)
  const [excluindo, setExcluindo] = useState(false)

  useEffect(() => {
    let ativo = true
    categoriaApi
      .listar(tipo)
      .then((dados) => {
        if (ativo) setResultado({ chave, categorias: dados, erro: null })
      })
      .catch((falha: unknown) => {
        if (ativo) setResultado({ chave, categorias: [], erro: extrairProblema(falha).detail })
      })
    return () => {
      ativo = false
    }
  }, [tipo, chave])

  function alterarFiltro(novoTipo: TipoMovimentacao | undefined) {
    setParametros(novoTipo ? { tipo: novoTipo } : {})
  }

  const cancelarExclusao = useCallback(() => setEmExclusao(null), [])

  async function confirmarExclusao() {
    if (!emExclusao) return
    const categoria = emExclusao
    setExcluindo(true)
    try {
      await categoriaApi.excluir(categoria.id)
      setResultado((atual) =>
        atual && { ...atual, categorias: atual.categorias.filter((item) => item.id !== categoria.id) },
      )
      setAviso({ tipo: 'sucesso', texto: 'Categoria excluída com sucesso.' })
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
        <h1>Categorias</h1>
        <Link to="/categorias/nova" className="botao">
          Nova categoria
        </Link>
      </div>

      {aviso && <Mensagem tipo={aviso.tipo}>{aviso.texto}</Mensagem>}
      {erroCarga && <Mensagem tipo="erro">{erroCarga}</Mensagem>}

      <FiltroTipo value={tipo} onChange={alterarFiltro} />

      {carregando ? (
        <p>Carregando...</p>
      ) : (
        !erroCarga &&
        (categorias.length === 0 ? (
          <p>Nenhuma categoria cadastrada.</p>
        ) : (
          <CategoriaLista categorias={categorias} onExcluir={setEmExclusao} />
        ))
      )}

      {emExclusao && (
        <ConfirmacaoDialog
          titulo="Excluir categoria"
          mensagem={`Deseja excluir a categoria "${emExclusao.nome}"?`}
          onConfirmar={confirmarExclusao}
          onCancelar={cancelarExclusao}
          processando={excluindo}
        />
      )}
    </section>
  )
}
