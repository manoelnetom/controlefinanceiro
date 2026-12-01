import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { CategoriaForm } from '../components/CategoriaForm'
import type { Problema } from '../types/problema'

describe('CategoriaForm', () => {
  it('não envia e mostra mensagem quando o nome está vazio ou só com espaços', async () => {
    const onSubmit = vi.fn()
    render(<CategoriaForm onSubmit={onSubmit} />)

    await userEvent.type(screen.getByLabelText('Nome'), '   ')
    await userEvent.click(screen.getByLabelText('Despesa'))
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))

    expect(screen.getByText('O nome da categoria é obrigatório.')).toBeInTheDocument()
    expect(screen.getByLabelText('Nome')).toHaveAttribute('aria-invalid', 'true')
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('não envia e mostra mensagem quando o tipo não foi escolhido', async () => {
    const onSubmit = vi.fn()
    render(<CategoriaForm onSubmit={onSubmit} />)

    await userEvent.type(screen.getByLabelText('Nome'), 'Lazer')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))

    expect(screen.getByText('O tipo da categoria é obrigatório.')).toBeInTheDocument()
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('envia nome, tipo e descrição sem espaços nas pontas', async () => {
    const onSubmit = vi.fn()
    render(<CategoriaForm onSubmit={onSubmit} />)

    await userEvent.type(screen.getByLabelText('Nome'), '  Alimentação ')
    await userEvent.click(screen.getByLabelText('Despesa'))
    await userEvent.type(screen.getByLabelText('Descrição (opcional)'), ' Mercado ')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))

    expect(onSubmit).toHaveBeenCalledWith({ nome: 'Alimentação', tipo: 'DESPESA', descricao: 'Mercado' })
  })

  it('mostra erros de campo vindos do backend junto ao campo', () => {
    const problema: Problema = {
      status: 400,
      title: 'Dados inválidos',
      detail: 'O nome deve ter no máximo 100 caracteres.',
      codigo: 'VALIDACAO',
      erros: [{ campo: 'nome', mensagem: 'O nome deve ter no máximo 100 caracteres.' }],
    }
    render(<CategoriaForm onSubmit={vi.fn()} problema={problema} />)

    const campoNome = screen.getByLabelText('Nome')
    expect(campoNome).toHaveAttribute('aria-invalid', 'true')
    expect(campoNome).toHaveAccessibleDescription('O nome deve ter no máximo 100 caracteres.')
  })

  it('mostra o detail de um conflito (409) no topo do formulário', () => {
    const problema: Problema = {
      status: 409,
      title: 'Categoria duplicada',
      detail: 'Já existe uma categoria do tipo DESPESA com o nome "Alimentação".',
      codigo: 'CATEGORIA_DUPLICADA',
    }
    render(<CategoriaForm onSubmit={vi.fn()} problema={problema} />)

    expect(screen.getByRole('alert')).toHaveTextContent(
      'Já existe uma categoria do tipo DESPESA com o nome "Alimentação".',
    )
  })

  it('exibe o tipo como somente leitura quando solicitado', () => {
    render(
      <CategoriaForm
        onSubmit={vi.fn()}
        tipoSomenteLeitura
        valoresIniciais={{ nome: 'Mercado', tipo: 'DESPESA', descricao: null }}
      />,
    )

    expect(screen.queryByLabelText('Receita')).not.toBeInTheDocument()
    expect(screen.getByText('Despesa')).toBeInTheDocument()
    expect(screen.getByText('O tipo não pode ser alterado após a criação.')).toBeInTheDocument()
  })
})
