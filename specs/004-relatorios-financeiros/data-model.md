# Data Model: Relatórios Financeiros

**Feature**: `004-relatorios-financeiros` | **Date**: 2026-12-01

**Nenhuma entidade, tabela ou migração nova.** Tudo é calculado sob demanda a partir de
`movimentacao` e `categoria` (001/002). Modelos abaixo são records Java (entrada/saída) ou
projeções de consultas agregadas.

## Entrada

### `FiltroRelatorio` (montado no controller a partir de `@RequestParam` individuais — research R1)

| Campo | Tipo | Regras |
|---|---|---|
| `dataInicio` | `LocalDate` | obrigatório — ausente → `400 VALIDACAO` "A data inicial é obrigatória."; mal formatada → `400 REQUISICAO_INVALIDA` |
| `dataFim` | `LocalDate` | obrigatório — "A data final é obrigatória."; `dataInicio <= dataFim` (`PERIODO_INVALIDO` "A data inicial deve ser anterior ou igual à data final.") |
| `tipo` | `TipoMovimentacao` | opcional (RECEITA/DESPESA); inválido → `400 TIPO_INVALIDO` |
| `categoriaId` | `Long` | opcional; deve existir (`CATEGORIA_NAO_ENCONTRADA`) |

Os filtros valem para **todas** as seções e exportações (Clarification Q1).

### Comparação: `referenciaInicio`, `referenciaFim` (`LocalDate`, opcionais, ambos ou nenhum — só uma → `ReferenciaIncompletaException`, `400 VALIDACAO` "Informe as duas datas do período de referência.")

Ausentes → período imediatamente anterior de mesma duração:
`duracao = dias(dataInicio..dataFim)`; `referenciaFim = dataInicio − 1 dia`;
`referenciaInicio = referenciaFim − (duracao − 1) dias`.
Ex.: 01/11/2026–30/11/2026 (30 dias) → 02/10/2026–31/10/2026.

## Projeções (repositório)

| Record | Campos | Consulta |
|---|---|---|
| `TotalPorTipo` | `TipoMovimentacao tipo`, `BigDecimal total`, `Long quantidade` | `group by tipo` com filtros |
| `TotalCategoriaTipo` | `Long categoriaId`, `String nome`, `TipoMovimentacao tipo`, `BigDecimal total`, `Long quantidade` | `group by categoria, tipo` com filtros, ordem total desc, nome asc |

## Saídas

### `ResumoRelatorioResponse`

`(LocalDate dataInicio, LocalDate dataFim, TipoMovimentacao tipo, Long categoriaId,
BigDecimal totalReceitas, BigDecimal totalDespesas, BigDecimal saldo, long quantidadeReceitas,
long quantidadeDespesas)` — tipos ausentes → `0`; `saldo = totalReceitas − totalDespesas`.

### `CategoriasRelatorioResponse`

`(BigDecimal totalReceitas, BigDecimal totalDespesas, List<CategoriaRelatorio> receitas,
List<CategoriaRelatorio> despesas)`

`CategoriaRelatorio(Long categoriaId, String nome, BigDecimal valor, long quantidade, BigDecimal percentual)`
— todas as categorias com movimentação; percentual por tipo, 1 casa, maior resto (Σ = 100,0;
Σ valor = total do tipo); lista vazia quando o tipo não tem movimentações ou foi excluído pelo
filtro de tipo.

### `ComparacaoPeriodosResponse`

`(ResumoRelatorioResponse analisado, ResumoRelatorioResponse referencia, Diferenca receitas,
Diferenca despesas, Diferenca saldo)`

`Diferenca(BigDecimal absoluta, BigDecimal percentual)` — `absoluta = analisado − referência`;
`percentual = (analisado − referência) / |referência| × 100`, HALF_UP, 1 casa; `null` quando
`referência = 0` ("sem base de comparação").

### `PaginaMovimentacoes`

`(List<MovimentacaoResponse> itens, int pagina, int tamanhoPagina, long totalItens, int totalPaginas)`
— `tamanhoPagina = 50`; ordem data desc, id desc; `MovimentacaoResponse` da 002.

### Exportações (arquivos, não persistidos)

| Formato | Conteúdo | Regras |
|---|---|---|
| CSV `secao=resumo` | `Indicador;Valor` | Período, Filtros, Gerado em, totais, saldo, quantidades (zeros se vazio) |
| CSV `secao=categorias` | `Tipo;Categoria;Valor;Quantidade;Percentual` | despesas e depois receitas, ordem da tela; Tipo "Despesa"/"Receita"; vazio → só cabeçalho |
| CSV `secao=movimentacoes` | `Data;Descrição;Categoria;Tipo;Valor` | todas as do filtro (sem paginação); Tipo "Despesa"/"Receita"; vazio → só cabeçalho |
| PDF | resumo, categorias (tabela + gráfico), comparação (tabela + gráfico), detalhamento | A4; mesmos valores do JSON |

Formato numérico do CSV: `1234,56` (sem `R$`, sem separador de milhar), percentual `77,4`,
datas `DD/MM/AAAA`, UTF-8 com BOM, `;`, `\r\n`.

## Exemplos (cenários da spec)

```text
Período 15/10–30/11/2026, sem filtros:
  receitas 800.50 (1), despesas 1550.75 (2), saldo −750.25
Categorias de despesa: Moradia 1200.00 (1) 77.4% · Alimentação 350.75 (2) 22.6%
Comparação A = nov/2026 (5800.50 / 1550.75 / 4249.75) × B = out/2026 (5000.00 / 1240.60 / 3759.40):
  receitas +800.50 (+16.0) · despesas +310.15 (+25.0) · saldo +490.35 (+13.0)
Saldo de referência negativo: A = 100.00, B = −200.00 → diferença +300.00, percentual +150.0
```
