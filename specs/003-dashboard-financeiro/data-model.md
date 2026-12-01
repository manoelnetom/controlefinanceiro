# Data Model: Dashboard Financeiro

**Feature**: `003-dashboard-financeiro` | **Date**: 2026-12-01

**Nenhuma entidade, tabela ou migração nova.** O dashboard só lê `movimentacao` e `categoria`
(001/002). Todos os modelos abaixo são **calculados por requisição** e trafegam como records Java
(DTOs de resposta) ou projeções de consultas agregadas.

## Fonte dos dados

```text
categoria (001) 1 ──── 0..N movimentacao (002)
                         data, valor NUMERIC(15,2), tipo RECEITA|DESPESA
Índice existente: idx_movimentacao_data_id (data DESC, id DESC)
```

## Projeções de consulta (pacote `dto`, usadas pelo repositório)

| Record | Campos | Consulta |
|---|---|---|
| `TotaisPeriodo` *(002, reutilizado)* | `receitas`, `despesas` | `totaisNoPeriodo(inicio, fim)` |
| `TotalMensalPorTipo` | `Integer ano`, `Integer mes`, `TipoMovimentacao tipo`, `BigDecimal total` (`Integer` porque `year()`/`month()` da JPQL devolvem `Integer`) | `totaisMensaisPorTipo(inicio, fim)` — group by ano, mês, tipo |
| `TotalPorCategoria` | `Long categoriaId`, `String nome`, `BigDecimal total` | `despesasPorCategoria(inicio, fim)` — group by categoria, ordem total desc, nome asc |

## Respostas (records)

### `IndicadoresMesResponse`

| Campo | Tipo | Regra |
|---|---|---|
| `mes` | `YearMonth` (JSON `"2026-11"`) | mês selecionado |
| `receitas` | `IndicadorResponse` | ver abaixo |
| `despesas` | `IndicadorResponse` | ver abaixo |
| `saldo` | `IndicadorSaldoResponse` | ver abaixo |

`IndicadorResponse(BigDecimal atual, BigDecimal anterior, BigDecimal variacaoPercentual, Tendencia tendencia, Boolean favoravel)`

- `variacaoPercentual` = `null` quando `anterior == 0` (sem base de comparação — FR-003); senão
  `(atual − anterior) / anterior × 100`, escala 1, `HALF_UP`.
- `tendencia` ∈ {`ALTA`, `BAIXA`, `ESTAVEL`} (comparação atual × anterior).
- `favoravel`: receitas → `ALTA`; despesas → `BAIXA`; `ESTAVEL` → `null`.

`IndicadorSaldoResponse(BigDecimal atual, BigDecimal anterior, BigDecimal diferenca, Tendencia tendencia, Boolean favoravel)`

- `atual`/`anterior` = saldos do `ResumoFinanceiroService` (receitas − despesas).
- `diferenca` = `atual − anterior` (pode ser negativa); `favoravel` = `diferenca > 0`
  (`ESTAVEL` → `null`). Nunca há percentual para o saldo.

### `EvolucaoMensalResponse`

`(YearMonth mesFinal, List<MesResumo> meses)` — sempre **6** itens em ordem cronológica
(`mesFinal − 5` … `mesFinal`).

`MesResumo(YearMonth mes, BigDecimal receitas, BigDecimal despesas, BigDecimal saldo)` — meses sem
movimentações com `0` nos três campos.

### `DespesasPorCategoriaResponse`

`(YearMonth mes, BigDecimal totalDespesas, List<ParticipacaoCategoria> categorias)`

`ParticipacaoCategoria(Long categoriaId, String nome, BigDecimal valor, BigDecimal percentual, int quantidadeAgrupada)`

| Regra | Detalhe |
|---|---|
| Ordem | valor desc, depois nome asc (vinda da consulta) |
| Limite | até 5 categorias; com 6 ou mais, a 6ª posição é `"Outras"` (`categoriaId = null`, `quantidadeAgrupada` = nº de categorias agrupadas) |
| Valor de "Outras" | soma BigDecimal dos valores originais das categorias agrupadas |
| Invariante | `Σ valor == totalDespesas` (exato) |
| Percentual | escala 1, método do maior resto; `Σ percentual == 100.0` |
| Mês sem despesas | `totalDespesas = 0`, `categorias = []` |

### Últimas movimentações

Reutiliza `MovimentacaoResponse` (002) da listagem `GET /api/movimentacoes` com `limite=5`.

## Exemplo de cálculo (cenários da spec)

```text
Novembro/2026: receitas 5800.50, despesas 1550.75 → saldo 4249.75
Outubro/2026:  receitas 5000.00, despesas 1240.60 → saldo 3759.40
Despesas: (1550.75 − 1240.60) / 1240.60 × 100 = 25.000… → 25.0  tendência ALTA, favorável = false
Receitas: (5800.50 − 5000.00) / 5000.00 × 100 = 16.01   → 16.0  tendência ALTA, favorável = true
Saldo:    4249.75 − 3759.40 = 490.35                            tendência ALTA, favorável = true

Composição de novembro: Moradia 1200.00, Alimentação 350.75 (total 1550.75)
  exatos: 77.381…% e 22.618…% → décimos: 773 (resto .81) e 226 (resto .18) = 999
  1 décimo restante → maior resto (Moradia) → 77.4% e 22.6% (soma 100.0)
```
