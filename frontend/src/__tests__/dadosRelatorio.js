/** Respostas da API de relatórios (novembro/2026 do quickstart) para os testes. */
export const RESUMO = {
  dataInicio: '2026-11-01',
  dataFim: '2026-11-30',
  tipo: null,
  categoriaId: null,
  totalReceitas: 5800.5,
  totalDespesas: 1550.75,
  saldo: 4249.75,
  quantidadeReceitas: 2,
  quantidadeDespesas: 3,
}

export const CATEGORIAS = {
  totalReceitas: 5800.5,
  totalDespesas: 1550.75,
  receitas: [
    { categoriaId: 1, nome: 'Salário', valor: 5000, quantidade: 1, percentual: 86.2 },
    { categoriaId: 2, nome: 'Freelance', valor: 800.5, quantidade: 1, percentual: 13.8 },
  ],
  despesas: [
    { categoriaId: 3, nome: 'Moradia', valor: 1200, quantidade: 1, percentual: 77.4 },
    { categoriaId: 4, nome: 'Alimentação', valor: 350.75, quantidade: 2, percentual: 22.6 },
  ],
}

export const COMPARACAO = {
  analisado: RESUMO,
  referencia: {
    ...RESUMO,
    dataInicio: '2026-10-02',
    dataFim: '2026-10-31',
    totalReceitas: 5000,
    totalDespesas: 1240.6,
    saldo: 3759.4,
  },
  receitas: { absoluta: 800.5, percentual: 16.0 },
  despesas: { absoluta: 310.15, percentual: 25.0 },
  saldo: { absoluta: 490.35, percentual: 13.0 },
}

export function pagina({ pagina = 0, totalItens = 2, totalPaginas = 1 } = {}) {
  return {
    itens: [
      {
        id: 10,
        descricao: 'Supermercado',
        valor: 200.75,
        data: '2026-11-10',
        tipo: 'DESPESA',
        categoriaId: 4,
        categoriaNome: 'Alimentação',
      },
      {
        id: 11,
        descricao: 'Freela',
        valor: 800.5,
        data: '2026-11-20',
        tipo: 'RECEITA',
        categoriaId: 2,
        categoriaNome: 'Freelance',
      },
    ],
    pagina,
    tamanhoPagina: 50,
    totalItens,
    totalPaginas,
  }
}
