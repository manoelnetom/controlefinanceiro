import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { categoriaApi } from '../api/categoriaApi'
import { movimentacaoApi } from '../api/movimentacaoApi'
import { MovimentacaoFormPage } from '../pages/MovimentacaoFormPage'
import { erroDaApi } from './utilitarios'

vi.mock('../api/categoriaApi', () => ({ categoriaApi: { listar: vi.fn() } }))
vi.mock('../api/movimentacaoApi', () => ({
  movimentacaoApi: { criar: vi.fn(), buscarPorId: vi.fn(), alterar: vi.fn() },
}))

const SUPERMERCADO = {
  id: 7,
  descricao: 'Supermercado',
  valor: 350.75,
  data: '2026-11-10',
  tipo: 'DESPESA',
  categoriaId: 2,
  categoriaNome: 'Alimentação',
}

function renderizarRegistro() {
  render(
    <MemoryRouter initialEntries={[{ pathname: '/movimentacoes/nova', state: { voltarPara: '?tipo=DESPESA' } }]}>
      <Routes>
        <Route path="/movimentacoes/nova" element={<MovimentacaoFormPage />} />
        <Route path="/movimentacoes" element={<p>Lista de movimentações</p>} />
      </Routes>
    </MemoryRouter>,
  )
}

async function preencherEEnviar() {
  await userEvent.click(screen.getByLabelText('Despesa'))
  const categoria = screen.getByLabelText('Categoria')
  await waitFor(() => expect(categoria).not.toBeDisabled())
  await userEvent.selectOptions(categoria, 'Alimentação')
  await userEvent.type(screen.getByLabelText('Descrição'), 'Supermercado')
  await userEvent.type(screen.getByLabelText('Valor'), '350,75')
  await userEvent.clear(screen.getByLabelText('Data'))
  await userEvent.type(screen.getByLabelText('Data'), '2026-11-10')
  await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))
}

describe('MovimentacaoFormPage — registro', () => {
  beforeEach(() => {
    vi.mocked(categoriaApi.listar).mockResolvedValue([{ id: 2, nome: 'Alimentação', tipo: 'DESPESA', descricao: null }])
    vi.mocked(movimentacaoApi.criar).mockReset()
  })

  it('exibe a movimentação criada após o registro', async () => {
    vi.mocked(movimentacaoApi.criar).mockResolvedValue(SUPERMERCADO)
    renderizarRegistro()

    await preencherEEnviar()

    expect(await screen.findByText('Movimentação registrada com sucesso.')).toBeInTheDocument()
    expect(screen.getByText('10/11/2026')).toBeInTheDocument()
    expect(screen.getByText('Supermercado')).toBeInTheDocument()
    expect(screen.getByText('Alimentação')).toBeInTheDocument()
    expect(screen.getByText('R$ 350,75')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Ver movimentações' })).toHaveAttribute('href', '/movimentacoes?tipo=DESPESA')
    expect(movimentacaoApi.criar).toHaveBeenCalledWith({
      descricao: 'Supermercado',
      valor: 350.75,
      data: '2026-11-10',
      tipo: 'DESPESA',
      categoriaId: 2,
    })
  })

  it('"Registrar outra" volta ao formulário vazio', async () => {
    vi.mocked(movimentacaoApi.criar).mockResolvedValue(SUPERMERCADO)
    renderizarRegistro()
    await preencherEEnviar()

    await userEvent.click(await screen.findByRole('button', { name: 'Registrar outra' }))

    expect(screen.getByLabelText('Descrição')).toHaveValue('')
    expect(screen.getByLabelText('Valor')).toHaveValue('')
  })

  it('mostra o detail do backend quando a categoria é incompatível', async () => {
    vi.mocked(movimentacaoApi.criar).mockRejectedValue(
      erroDaApi({
        status: 400,
        title: 'Categoria incompatível',
        detail: 'A categoria "Alimentação" é do tipo DESPESA e não pode ser usada em uma movimentação do tipo RECEITA.',
        codigo: 'CATEGORIA_INCOMPATIVEL',
      }),
    )
    renderizarRegistro()

    await preencherEEnviar()

    expect(await screen.findByRole('alert')).toHaveTextContent('não pode ser usada em uma movimentação do tipo RECEITA')
  })
})

function renderizarEdicao(id = 7) {
  render(
    <MemoryRouter initialEntries={[{ pathname: `/movimentacoes/${id}/editar`, state: { voltarPara: '?tipo=DESPESA' } }]}>
      <Routes>
        <Route path="/movimentacoes/:id/editar" element={<MovimentacaoFormPage />} />
        <Route path="/movimentacoes" element={<ListaFalsa />} />
      </Routes>
    </MemoryRouter>,
  )
}

function ListaFalsa() {
  const location = useLocation()
  return (
    <p>
      Lista {location.search} {location.state?.mensagem}
    </p>
  )
}

describe('MovimentacaoFormPage — edição', () => {
  beforeEach(() => {
    vi.mocked(categoriaApi.listar).mockResolvedValue([{ id: 2, nome: 'Alimentação', tipo: 'DESPESA', descricao: null }])
    vi.mocked(movimentacaoApi.buscarPorId).mockReset()
    vi.mocked(movimentacaoApi.alterar).mockReset()
  })

  it('carrega e preenche o formulário com os dados da movimentação', async () => {
    vi.mocked(movimentacaoApi.buscarPorId).mockResolvedValue(SUPERMERCADO)
    renderizarEdicao()

    expect(await screen.findByLabelText('Descrição')).toHaveValue('Supermercado')
    expect(movimentacaoApi.buscarPorId).toHaveBeenCalledWith(7)
    expect(screen.getByLabelText('Despesa')).toBeChecked()
    expect(screen.getByLabelText('Valor')).toHaveValue('350,75')
    expect(screen.getByLabelText('Data')).toHaveValue('2026-11-10')
    await waitFor(() => expect(screen.getByLabelText('Categoria')).toHaveValue('2'))
  })

  it('salva todos os campos e volta para a listagem com os filtros e a mensagem', async () => {
    vi.mocked(movimentacaoApi.buscarPorId).mockResolvedValue(SUPERMERCADO)
    vi.mocked(movimentacaoApi.alterar).mockResolvedValue({ ...SUPERMERCADO, valor: 420 })
    renderizarEdicao()

    const valor = await screen.findByLabelText('Valor')
    await waitFor(() => expect(screen.getByLabelText('Categoria')).toHaveValue('2'))
    await userEvent.clear(valor)
    await userEvent.type(valor, '420,00')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }))

    expect(movimentacaoApi.alterar).toHaveBeenCalledWith(7, {
      descricao: 'Supermercado',
      valor: 420,
      data: '2026-11-10',
      tipo: 'DESPESA',
      categoriaId: 2,
    })
    expect(await screen.findByText(/Lista \?tipo=DESPESA Movimentação atualizada com sucesso\./)).toBeInTheDocument()
  })

  it('mostra "Movimentação não encontrada" quando a API retorna 404', async () => {
    vi.mocked(movimentacaoApi.buscarPorId).mockRejectedValue(
      erroDaApi({
        status: 404,
        title: 'Movimentação não encontrada',
        detail: 'Movimentação com identificador 7 não encontrada.',
        codigo: 'MOVIMENTACAO_NAO_ENCONTRADA',
      }),
    )
    renderizarEdicao()

    expect(await screen.findByRole('heading', { name: 'Movimentação não encontrada' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Voltar para movimentações' })).toHaveAttribute('href', '/movimentacoes?tipo=DESPESA')
  })
})

