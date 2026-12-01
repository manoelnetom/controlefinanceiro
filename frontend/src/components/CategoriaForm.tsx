import { useId, useState, type FormEvent } from 'react'
import { ROTULO_TIPO, TIPOS_MOVIMENTACAO, type TipoMovimentacao } from '../types/categoria'
import type { Problema } from '../types/problema'
import { Mensagem } from './Mensagem'

const MENSAGENS = {
  nomeObrigatorio: 'O nome da categoria é obrigatório.',
  nomeTamanho: 'O nome deve ter no máximo 100 caracteres.',
  tipoObrigatorio: 'O tipo da categoria é obrigatório.',
  descricaoTamanho: 'A descrição deve ter no máximo 255 caracteres.',
} as const

const TAMANHO_MAXIMO_NOME = 100
const TAMANHO_MAXIMO_DESCRICAO = 255

export interface DadosCategoriaForm {
  nome: string
  tipo: TipoMovimentacao
  descricao: string | null
}

interface ValoresIniciais {
  nome: string
  tipo?: TipoMovimentacao
  descricao: string | null
}

interface CategoriaFormProps {
  onSubmit: (dados: DadosCategoriaForm) => void | Promise<void>
  valoresIniciais?: ValoresIniciais
  tipoSomenteLeitura?: boolean
  problema?: Problema | null
  enviando?: boolean
}

type Erros = Partial<Record<'nome' | 'tipo' | 'descricao', string>>

function validar(nome: string, tipo: TipoMovimentacao | '', descricao: string): Erros {
  const erros: Erros = {}
  if (nome.trim() === '') erros.nome = MENSAGENS.nomeObrigatorio
  else if (nome.trim().length > TAMANHO_MAXIMO_NOME) erros.nome = MENSAGENS.nomeTamanho
  if (tipo === '') erros.tipo = MENSAGENS.tipoObrigatorio
  if (descricao.trim().length > TAMANHO_MAXIMO_DESCRICAO) erros.descricao = MENSAGENS.descricaoTamanho
  return erros
}

function errosDoBackend(problema?: Problema | null): Erros {
  const erros: Erros = {}
  for (const erro of problema?.erros ?? []) {
    if (erro.campo === 'nome' || erro.campo === 'tipo' || erro.campo === 'descricao') {
      erros[erro.campo] ??= erro.mensagem
    }
  }
  return erros
}

export function CategoriaForm({
  onSubmit,
  valoresIniciais,
  tipoSomenteLeitura = false,
  problema,
  enviando = false,
}: CategoriaFormProps) {
  const id = useId()
  const [nome, setNome] = useState(valoresIniciais?.nome ?? '')
  const [tipo, setTipo] = useState<TipoMovimentacao | ''>(valoresIniciais?.tipo ?? '')
  const [descricao, setDescricao] = useState(valoresIniciais?.descricao ?? '')
  const [errosLocais, setErrosLocais] = useState<Erros>({})

  const erros: Erros = { ...errosDoBackend(problema), ...errosLocais }
  const mostrarProblemaGeral = problema && !(problema.erros && problema.erros.length > 0)

  function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    const novosErros = validar(nome, tipo, descricao)
    setErrosLocais(novosErros)
    if (Object.keys(novosErros).length > 0 || tipo === '') return
    const descricaoLimpa = descricao.trim()
    void onSubmit({ nome: nome.trim(), tipo, descricao: descricaoLimpa === '' ? null : descricaoLimpa })
  }

  const idErro = (campo: keyof Erros) => (erros[campo] ? `${id}-${campo}-erro` : undefined)

  return (
    <form className="formulario" onSubmit={enviar} noValidate>
      {mostrarProblemaGeral && <Mensagem tipo="erro">{problema.detail}</Mensagem>}

      <div className="campo">
        <label htmlFor={`${id}-nome`}>Nome</label>
        <input
          id={`${id}-nome`}
          type="text"
          value={nome}
          maxLength={TAMANHO_MAXIMO_NOME}
          onChange={(e) => setNome(e.target.value)}
          aria-invalid={erros.nome ? true : undefined}
          aria-describedby={idErro('nome')}
        />
        {erros.nome && (
          <span id={idErro('nome')} className="erro-campo">
            {erros.nome}
          </span>
        )}
      </div>

      <div className="campo">
        {tipoSomenteLeitura ? (
          <>
            <span className="rotulo">Tipo</span>
            <span>
              {tipo && <span className={`badge badge-${tipo.toLowerCase()}`}>{ROTULO_TIPO[tipo]}</span>}
            </span>
            <span className="dica">O tipo não pode ser alterado após a criação.</span>
          </>
        ) : (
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
        )}
        {erros.tipo && (
          <span id={idErro('tipo')} className="erro-campo">
            {erros.tipo}
          </span>
        )}
      </div>

      <div className="campo">
        <label htmlFor={`${id}-descricao`}>Descrição (opcional)</label>
        <textarea
          id={`${id}-descricao`}
          value={descricao}
          maxLength={TAMANHO_MAXIMO_DESCRICAO}
          onChange={(e) => setDescricao(e.target.value)}
          aria-invalid={erros.descricao ? true : undefined}
          aria-describedby={idErro('descricao')}
        />
        {erros.descricao && (
          <span id={idErro('descricao')} className="erro-campo">
            {erros.descricao}
          </span>
        )}
      </div>

      <div>
        <button type="submit" disabled={enviando}>
          Salvar
        </button>
      </div>
    </form>
  )
}
