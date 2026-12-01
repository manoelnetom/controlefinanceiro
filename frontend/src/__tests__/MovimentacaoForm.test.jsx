import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { categoriaApi } from '../api/categoriaApi'
import { MovimentacaoForm } from '../components/MovimentacaoForm'

vi.mock('../api/categoriaApi', () => ({
  categoriaApi: { listar: vi.fn() },
}))

const CATEGORIAS = {
  RECEITA: [{ id: 1, nome: 'Salário', tipo: 'RECEITA', descricao: null }],
  DESPESA: [
    { id: 2, nome: 'Alimentação', tipo: 'DESPESA', descricao: null },
    { id: 3, nome: 'Transporte', tipo: 'DESPESA', descricao: null },
  ],
}

function renderizar(props = {}) {
  const onSubmit = vi.fn()
  render(
    <MemoryRouter>
      <MovimentacaoForm onSubmit={onSubmit} {...props} />
    </MemoryRouter>,
  )
  return onSubmit
}

async function opcoesDeCategoria() {
  const select = screen.getByLabelText('Categoria')
  await waitFor(() => expect(select).not.toBeDisabled())
  return within(select)
    .getAllByRole('option')
    .map((opcao) => opcao.textContent)
}

describe('MovimentacaoForm', () => {
  beforeEach(() => {
    vi.mocked(categoriaApi.listar).mockReset()
    vi.mocked(categoriaApi.listar).mockImplementation(async (tipo) => CATEGORIAS[tipo] ?? [])
  })

  it('lista apenas as categorias do tipo escolhido', async () => {
    renderizar()

    await userEvent.click(screen.getByLabelText('Despesa'))

    expect(categoriaApi.listar).toHaveBeenCalledWith('DESPESA')
    expect(await opcoesDeCategoria()).toEqual(['Selecione…', 'Alimentação', 'Transporte'])
  })

  it('ao trocar o tipo recarrega as categorias e limpa a categoria incompatível', async () => {
    renderizar()
    await userEvent.click(screen.getByLabelText('Despesa'))
    await opcoesDeCategoria()
    await userEvent.selectOptions(screen.getByLabelText('Categoria'), 'Alimentação')

    await userEvent.click(screen.getByLabelText('Receita'))

    expect(categoriaApi.listar).toHaveBeenLastCalledWith('RECEITA')
    expect(await opcoesDeCategoria()).toEqual(['Selecione…', 'Salário'])
    expect(screen.getByLabelText('Categoria')).toHaveValue('')
  })

  it('não envia e mostra as mensagens dos campos obrigatórios', async () => {
    const onSubmit = renderizar()

    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))

    expect(screen.getByText('A descrição é obrigatória.')).toBeInTheDocument()
    expect(screen.getByText('O valor é obrigatório.')).toBeInTheDocument()
    expect(screen.getByText('O tipo da movimentação é obrigatório.')).toBeInTheDocument()
    expect(screen.getByText('A categoria é obrigatória.')).toBeInTheDocument()
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('recusa valor zero', async () => {
    const onSubmit = renderizar()

    await userEvent.type(screen.getByLabelText('Valor'), '0')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))

    expect(screen.getByText('O valor deve ser maior que zero.')).toBeInTheDocument()
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('envia o valor digitado com vírgula como número', async () => {
    const onSubmit = renderizar()

    await userEvent.click(screen.getByLabelText('Despesa'))
    await opcoesDeCategoria()
    await userEvent.selectOptions(screen.getByLabelText('Categoria'), 'Alimentação')
    await userEvent.type(screen.getByLabelText('Descrição'), '  Supermercado ')
    await userEvent.type(screen.getByLabelText('Valor'), '1.234,56')
    await userEvent.clear(screen.getByLabelText('Data'))
    await userEvent.type(screen.getByLabelText('Data'), '2026-11-10')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))

    expect(onSubmit).toHaveBeenCalledWith({
      descricao: 'Supermercado',
      valor: 1234.56,
      data: '2026-11-10',
      tipo: 'DESPESA',
      categoriaId: 2,
    })
  })

  it('avisa quando não há categorias do tipo escolhido', async () => {
    vi.mocked(categoriaApi.listar).mockResolvedValue([])
    renderizar()

    await userEvent.click(screen.getByLabelText('Despesa'))

    expect(await screen.findByText('Cadastre uma categoria de despesa antes de registrar.')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Cadastrar categoria' })).toHaveAttribute('href', '/categorias/nova')
  })

  it('mostra erros do backend junto ao campo e o detail geral no topo', () => {
    renderizar({
      problema: {
        status: 400,
        title: 'Dados inválidos',
        detail: 'O valor deve ser maior que zero.',
        codigo: 'VALIDACAO',
        erros: [{ campo: 'valor', mensagem: 'O valor deve ser maior que zero.' }],
      },
    })
    expect(screen.getByLabelText('Valor')).toHaveAccessibleDescription('O valor deve ser maior que zero.')
  })

  it('mostra no topo um erro de regra de negócio', () => {
    renderizar({
      problema: {
        status: 400,
        title: 'Categoria incompatível',
        detail: 'A categoria "Alimentação" é do tipo DESPESA e não pode ser usada em uma movimentação do tipo RECEITA.',
        codigo: 'CATEGORIA_INCOMPATIVEL',
      },
    })
    expect(screen.getByRole('alert')).toHaveTextContent('A categoria "Alimentação" é do tipo DESPESA')
  })
})
