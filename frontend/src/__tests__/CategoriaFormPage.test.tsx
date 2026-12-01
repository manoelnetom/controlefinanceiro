import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { categoriaApi } from '../api/categoriaApi'
import { CategoriaFormPage } from '../pages/CategoriaFormPage'
import { erroDaApi } from './utilitarios'

vi.mock('../api/categoriaApi', () => ({
  categoriaApi: {
    criar: vi.fn(),
    buscarPorId: vi.fn(),
    alterar: vi.fn(),
  },
}))

function renderizarCadastro() {
  render(
    <MemoryRouter initialEntries={['/categorias/nova']}>
      <Routes>
        <Route path="/categorias/nova" element={<CategoriaFormPage />} />
        <Route path="/categorias" element={<p>Lista de categorias</p>} />
      </Routes>
    </MemoryRouter>,
  )
}

async function preencherEEnviar() {
  await userEvent.type(screen.getByLabelText('Nome'), 'Alimentação')
  await userEvent.click(screen.getByLabelText('Despesa'))
  await userEvent.type(screen.getByLabelText('Descrição (opcional)'), 'Mercado')
  await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))
}

describe('CategoriaFormPage — cadastro', () => {
  beforeEach(() => {
    vi.mocked(categoriaApi.criar).mockReset()
  })

  it('exibe a categoria criada após o cadastro', async () => {
    vi.mocked(categoriaApi.criar).mockResolvedValue({
      id: 1,
      nome: 'Alimentação',
      tipo: 'DESPESA',
      descricao: 'Mercado',
    })
    renderizarCadastro()

    await preencherEEnviar()

    expect(await screen.findByText('Categoria cadastrada com sucesso.')).toBeInTheDocument()
    expect(screen.getByText('Alimentação')).toBeInTheDocument()
    expect(screen.getByText('Despesa')).toBeInTheDocument()
    expect(screen.getByText('Mercado')).toBeInTheDocument()
    expect(categoriaApi.criar).toHaveBeenCalledWith({ nome: 'Alimentação', tipo: 'DESPESA', descricao: 'Mercado' })
  })

  it('"Cadastrar outra" volta ao formulário vazio', async () => {
    vi.mocked(categoriaApi.criar).mockResolvedValue({ id: 1, nome: 'Alimentação', tipo: 'DESPESA', descricao: null })
    renderizarCadastro()
    await preencherEEnviar()

    await userEvent.click(await screen.findByRole('button', { name: 'Cadastrar outra' }))

    expect(screen.getByLabelText('Nome')).toHaveValue('')
  })

  it('mostra o detail do backend quando a categoria é duplicada (409)', async () => {
    vi.mocked(categoriaApi.criar).mockRejectedValue(
      erroDaApi({
        status: 409,
        title: 'Categoria duplicada',
        detail: 'Já existe uma categoria do tipo DESPESA com o nome "Alimentação".',
        codigo: 'CATEGORIA_DUPLICADA',
      }),
    )
    renderizarCadastro()

    await preencherEEnviar()

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Já existe uma categoria do tipo DESPESA com o nome "Alimentação".',
    )
  })
})

function renderizarEdicao(id = 5) {
  render(
    <MemoryRouter initialEntries={[`/categorias/${id}/editar`]}>
      <Routes>
        <Route path="/categorias/:id/editar" element={<CategoriaFormPage />} />
        <Route path="/categorias" element={<p>Lista de categorias</p>} />
      </Routes>
    </MemoryRouter>,
  )
}

describe('CategoriaFormPage — edição', () => {
  beforeEach(() => {
    vi.mocked(categoriaApi.buscarPorId).mockReset()
    vi.mocked(categoriaApi.alterar).mockReset()
  })

  it('carrega a categoria e exibe o tipo como somente leitura', async () => {
    vi.mocked(categoriaApi.buscarPorId).mockResolvedValue({ id: 5, nome: 'Mercado', tipo: 'DESPESA', descricao: null })
    renderizarEdicao()

    expect(await screen.findByLabelText('Nome')).toHaveValue('Mercado')
    expect(categoriaApi.buscarPorId).toHaveBeenCalledWith(5)
    expect(screen.queryByLabelText('Receita')).not.toBeInTheDocument()
    expect(screen.getByText('O tipo não pode ser alterado após a criação.')).toBeInTheDocument()
  })

  it('salva apenas nome e descrição e volta para a listagem', async () => {
    vi.mocked(categoriaApi.buscarPorId).mockResolvedValue({ id: 5, nome: 'Mercado', tipo: 'DESPESA', descricao: null })
    vi.mocked(categoriaApi.alterar).mockResolvedValue({
      id: 5,
      nome: 'Supermercado',
      tipo: 'DESPESA',
      descricao: 'Compras do mês',
    })
    renderizarEdicao()

    const nome = await screen.findByLabelText('Nome')
    await userEvent.clear(nome)
    await userEvent.type(nome, 'Supermercado')
    await userEvent.type(screen.getByLabelText('Descrição (opcional)'), 'Compras do mês')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))

    expect(categoriaApi.alterar).toHaveBeenCalledWith(5, { nome: 'Supermercado', descricao: 'Compras do mês' })
    expect(await screen.findByText('Lista de categorias')).toBeInTheDocument()
  })

  it('mostra "Categoria não encontrada" quando a API retorna 404', async () => {
    vi.mocked(categoriaApi.buscarPorId).mockRejectedValue(
      erroDaApi({
        status: 404,
        title: 'Categoria não encontrada',
        detail: 'Categoria com identificador 5 não encontrada.',
        codigo: 'CATEGORIA_NAO_ENCONTRADA',
      }),
    )
    renderizarEdicao()

    expect(await screen.findByRole('heading', { name: 'Categoria não encontrada' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Voltar para categorias' })).toHaveAttribute('href', '/categorias')
  })
})
