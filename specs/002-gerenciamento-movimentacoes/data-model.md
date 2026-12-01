# Data Model: Gerenciamento de Movimentações Financeiras

**Feature**: `002-gerenciamento-movimentacoes` | **Date**: 2026-12-01

## Visão geral

```text
Categoria (001, reutilizada)  1 ──── 0..N  Movimentacao
   id, nome, nome_normalizado,               id, descricao, valor, data, tipo,
   tipo (imutável), descricao                categoria_id → categoria.id (ON DELETE RESTRICT)

Regra: movimentacao.tipo == categoria.tipo  (garantida no serviço; tipo da categoria é imutável)
```

## Enum: TipoMovimentacao (001, reutilizado — research R2)

`RECEITA`, `DESPESA`. Persistido como texto (`VARCHAR(10)` + `CHECK`).

## Entity: Movimentacao (tabela `movimentacao` — existente desde a 001, evoluída)

| Campo | Tipo Java | Coluna (existente) | Regras (spec) |
|---|---|---|---|
| id | `Long` | `id BIGINT GENERATED ALWAYS AS IDENTITY` PK | gerado (FR-002) |
| descricao | `String` | `descricao VARCHAR(255) NOT NULL` | obrigatória; trim; não vazia; ≤ 255 após trim (FR-004) |
| valor | `BigDecimal` | `valor NUMERIC(15,2) NOT NULL CHECK (valor > 0)` | obrigatório; > 0; ≤ 2 casas; ≤ 9.999.999.999.999,99 (FR-003, FR-013) |
| data | `LocalDate` | `data DATE NOT NULL` | obrigatória; passada, presente ou futura (FR-007) |
| tipo | `TipoMovimentacao` | `tipo VARCHAR(10) NOT NULL CHECK (tipo IN ('RECEITA','DESPESA'))` | obrigatório; igual ao tipo da categoria (FR-006) |
| categoria | `Categoria` (`@ManyToOne(fetch = LAZY, optional = false)`) | `categoria_id BIGINT NOT NULL` + FK `fk_movimentacao_categoria … ON DELETE RESTRICT` | obrigatória e existente (FR-005); impede excluir categoria em uso (FR-026) |

**Comportamento da entidade** (sem regras que dependam de outras entidades):
- construtor `Movimentacao(descricao, valor, data, tipo, categoria)` — já existe; passa a aplicar
  `trim` na descrição;
- `alterar(descricao, valor, data, tipo, categoria)` — novo; substitui todos os campos (FR-014).

As regras "categoria existe" e "tipo compatível" ficam no `MovimentacaoService` (research R7).

**Índices**:
- `idx_movimentacao_categoria_id (categoria_id)` — existente (001).
- `idx_movimentacao_data_id (data DESC, id DESC)` — novo em `V3__indices_movimentacao.sql`
  (ordenação e filtro por período — R5, R11).

**Ordenação padrão da listagem**: `data DESC, id DESC` (FR-008).

## Value objects / DTOs (records Java — não expõem entidades)

| Record | Campos | Uso |
|---|---|---|
| `MovimentacaoRequest` | `descricao`, `valor`, `data`, `tipo`, `categoriaId` | entrada de POST e PUT (mesmas validações — FR-014) |
| `MovimentacaoResponse` | `id`, `descricao`, `valor`, `data`, `tipo`, `categoriaId`, `categoriaNome` | saída de GET/POST/PUT |
| `FiltroMovimentacoes` | `tipo`, `categoriaId`, `dataInicio`, `dataFim` (todos opcionais) | parâmetros da listagem |
| `TotaisPeriodo` | `receitas`, `despesas` | projeção da consulta agregada (repositório) |
| `ResumoFinanceiroResponse` | `dataInicio`, `dataFim` (nulos = sem limite), `totalReceitas`, `totalDespesas`, `saldo` | saída do resumo |

Validações de `MovimentacaoRequest` (mensagens em pt-BR, mesmo padrão da 001):

| Campo | Restrições | Mensagem |
|---|---|---|
| descricao | `@NotBlank`, `@TamanhoMaximoSemEspacos(max = 255)` (001) | "A descrição é obrigatória." / "A descrição deve ter no máximo 255 caracteres." |
| valor | `@NotNull`, `@Positive`, `@Digits(integer = 13, fraction = 2)` | "O valor é obrigatório." / "O valor deve ser maior que zero." / "O valor deve ter no máximo 13 dígitos inteiros e 2 casas decimais." |
| data | `@NotNull` | "A data é obrigatória." |
| tipo | `@NotNull` | "O tipo da movimentação é obrigatório." |
| categoriaId | `@NotNull` | "A categoria é obrigatória." |

## Resumo Financeiro (calculado, não persistido)

```text
receitas = COALESCE(SUM(valor) WHERE tipo = RECEITA AND data ∈ [inicio, fim], 0)
despesas = COALESCE(SUM(valor) WHERE tipo = DESPESA AND data ∈ [inicio, fim], 0)
saldo    = receitas − despesas        (BigDecimal.subtract; pode ser negativo)
```

- Limites ausentes: `inicio = 0001-01-01`, `fim = 9999-12-31` (todo o histórico — FR-012).
- `inicio > fim` → `PERIODO_INVALIDO`.
- Filtros de tipo/categoria não se aplicam (Clarification Q1).

## Ciclo de vida da Movimentação

```text
[não existe] --registrar (válida, categoria existente e compatível)--> [registrada]
[registrada] --alterar (mesmas validações)--> [registrada]   (resumos refletem — FR-016)
[registrada] --excluir (confirmado)--> [removida definitivamente]
Qualquer operação inválida → recusada, sem alteração parcial.
```

## Migrações Flyway

- `V1`, `V2` — existentes (001), **não alteradas**.
- `V3__indices_movimentacao.sql` — `CREATE INDEX idx_movimentacao_data_id ON movimentacao (data DESC, id DESC);`
