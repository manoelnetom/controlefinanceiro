import { useEffect, useId, useState } from 'react'
import { Link } from 'react-router'
import { categoriaApi } from '../api/categoriaApi'
import { extrairProblema } from '../api/http'
import { ROTULO_TIPO, TIPOS_MOVIMENTACAO } from '../constants/tipoMovimentacao'
import { converterValor, formatarValorParaEdicao, paraDataIso } from '../utils/formatadores'
import { Mensagem } from './Mensagem'

/** Mesmas mensagens do backend (MensagensValidacao). */
const MENSAGENS = {
  descricaoObrigatoria: 'A descrição é obrigatória.',
  descricaoTamanho: 'A descrição deve ter no máximo 255 caracteres.',
  valorObrigatorio: 'O valor é obrigatório.',
  valorInvalido: 'Informe um valor numérico, por exemplo 1.234,56.',
  valorPositivo: 'O valor deve ser maior que zero.',
  valorDigitos: 'O valor deve ter no máximo 13 dígitos inteiros e 2 casas decimais.',
  dataObrigatoria: 'A data é obrigatória.',
  tipoObrigatorio: 'O tipo da movimentação é obrigatório.',
  categoriaObrigatoria: 'A categoria é obrigatória.',
}

const TAMANHO_MAXIMO_DESCRICAO = 255
const VALOR_MAXIMO = 9999999999999.99
const CAMPOS = ['descricao', 'valor', 'data', 'tipo', 'categoriaId']

function validarValor(texto) {
  if (texto.trim() === '') return MENSAGENS.valorObrigatorio
  const valor = converterValor(texto)
  if (valor === null) return MENSAGENS.valorInvalido
  if (valor <= 0) return MENSAGENS.valorPositivo
  const decimais = String(valor).split('.')[1] ?? ''
  if (decimais.length > 2 || valor > VALOR_MAXIMO) return MENSAGENS.valorDigitos
  return null
}

function validar({ descricao, valor, data, tipo, categoriaId }) {
  const erros = {}
  if (descricao.trim() === '') erros.descricao = MENSAGENS.descricaoObrigatoria
  else if (descricao.trim().length > TAMANHO_MAXIMO_DESCRICAO) erros.descricao = MENSAGENS.descricaoTamanho
  const erroValor = validarValor(valor)
  if (erroValor) erros.valor = erroValor
  if (data === '') erros.data = MENSAGENS.dataObrigatoria
  if (tipo === '') erros.tipo = MENSAGENS.tipoObrigatorio
  if (categoriaId === '') erros.categoriaId = MENSAGENS.categoriaObrigatoria
  return erros
}

function errosDoBackend(problema) {
  const erros = {}
  for (const erro of problema?.erros ?? []) {
    if (CAMPOS.includes(erro.campo)) erros[erro.campo] ??= erro.mensagem
  }
  return erros
}

/**
 * Formulário de registro e edição de movimentações. As categorias são carregadas da API de
 * categorias conforme o tipo escolhido (FR-022).
 */
export function MovimentacaoForm({ onSubmit, valoresIniciais, problema, enviando = false }) {
  const id = useId()
  const [descricao, setDescricao] = useState(valoresIniciais?.descricao ?? '')
  const [valor, setValor] = useState(
    valoresIniciais?.valor != null ? formatarValorParaEdicao(valoresIniciais.valor) : '',
  )
  const [data, setData] = useState(() => valoresIniciais?.data ?? paraDataIso(new Date()))
  const [tipo, setTipo] = useState(valoresIniciais?.tipo ?? '')
  const [categoriaId, setCategoriaId] = useState(
    valoresIniciais?.categoriaId != null ? String(valoresIniciais.categoriaId) : '',
  )
  const [categorias, setCategorias] = useState({ tipo: null, itens: [], erro: null })
  const [errosLocais, setErrosLocais] = useState({})

  useEffect(() => {
    if (!tipo) return undefined
    let ativo = true
    categoriaApi
      .listar(tipo)
      .then((itens) => {
        if (!ativo) return
        setCategorias({ tipo, itens, erro: null })
        setCategoriaId((atual) => (itens.some((categoria) => String(categoria.id) === atual) ? atual : ''))
      })
      .catch((erro) => {
        if (ativo) setCategorias({ tipo, itens: [], erro: extrairProblema(erro).detail })
      })
    return () => {
      ativo = false
    }
  }, [tipo])

  const categoriasCarregadas = categorias.tipo === tipo
  const semCategorias = tipo !== '' && categoriasCarregadas && !categorias.erro && categorias.itens.length === 0
  const erros = { ...errosDoBackend(problema), ...errosLocais }
  const mostrarProblemaGeral = problema && !(problema.erros && problema.erros.length > 0)
  const idErro = (campo) => (erros[campo] ? `${id}-${campo}-erro` : undefined)

  function enviar(evento) {
    evento.preventDefault()
    const novosErros = validar({ descricao, valor, data, tipo, categoriaId })
    setErrosLocais(novosErros)
    if (Object.keys(novosErros).length > 0) return
    void onSubmit({
      descricao: descricao.trim(),
      valor: converterValor(valor),
      data,
      tipo,
      categoriaId: Number(categoriaId),
    })
  }

  function erroDoCampo(campo) {
    return (
      erros[campo] && (
        <span id={idErro(campo)} className="erro-campo">
          {erros[campo]}
        </span>
      )
    )
  }

  return (
    <form className="formulario" onSubmit={enviar} noValidate>
      {mostrarProblemaGeral && <Mensagem tipo="erro">{problema.detail}</Mensagem>}

      <div className="campo">
        <fieldset aria-invalid={erros.tipo ? true : undefined} aria-describedby={idErro('tipo')}>
          <legend>Tipo</legend>
          {TIPOS_MOVIMENTACAO.map((opcao) => (
            <label key={opcao}>
              <input
                type="radio"
                name={`${id}-tipo`}
                value={opcao}
                checked={tipo === opcao}
                onChange={() => setTipo(opcao)}
              />
              {ROTULO_TIPO[opcao]}
            </label>
          ))}
        </fieldset>
        {erroDoCampo('tipo')}
      </div>

      <div className="campo">
        <label htmlFor={`${id}-categoria`}>Categoria</label>
        <select
          id={`${id}-categoria`}
          value={categoriaId}
          disabled={!tipo || !categoriasCarregadas}
          onChange={(e) => setCategoriaId(e.target.value)}
          aria-invalid={erros.categoriaId ? true : undefined}
          aria-describedby={idErro('categoriaId')}
        >
          <option value="">{tipo ? 'Selecione…' : 'Escolha o tipo primeiro'}</option>
          {categoriasCarregadas &&
            categorias.itens.map((categoria) => (
              <option key={categoria.id} value={String(categoria.id)}>
                {categoria.nome}
              </option>
            ))}
        </select>
        {semCategorias && (
          <span className="dica">
            Cadastre uma categoria de {ROTULO_TIPO[tipo].toLowerCase()} antes de registrar.{' '}
            <Link to="/categorias/nova">Cadastrar categoria</Link>
          </span>
        )}
        {categorias.erro && categoriasCarregadas && <span className="erro-campo">{categorias.erro}</span>}
        {erroDoCampo('categoriaId')}
      </div>

      <div className="campo">
        <label htmlFor={`${id}-descricao`}>Descrição</label>
        <input
          id={`${id}-descricao`}
          type="text"
          value={descricao}
          maxLength={TAMANHO_MAXIMO_DESCRICAO}
          onChange={(e) => setDescricao(e.target.value)}
          aria-invalid={erros.descricao ? true : undefined}
          aria-describedby={idErro('descricao')}
        />
        {erroDoCampo('descricao')}
      </div>

      <div className="campo">
        <label htmlFor={`${id}-valor`}>Valor</label>
        <input
          id={`${id}-valor`}
          type="text"
          inputMode="decimal"
          placeholder="0,00"
          value={valor}
          onChange={(e) => setValor(e.target.value)}
          aria-invalid={erros.valor ? true : undefined}
          aria-describedby={idErro('valor')}
        />
        {erroDoCampo('valor')}
      </div>

      <div className="campo">
        <label htmlFor={`${id}-data`}>Data</label>
        <input
          id={`${id}-data`}
          type="date"
          value={data}
          onChange={(e) => setData(e.target.value)}
          aria-invalid={erros.data ? true : undefined}
          aria-describedby={idErro('data')}
        />
        {erroDoCampo('data')}
      </div>

      <div>
        <button type="submit" disabled={enviando}>
          Salvar
        </button>
      </div>
    </form>
  )
}
