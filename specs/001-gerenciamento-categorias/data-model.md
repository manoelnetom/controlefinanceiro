# Data Model: Gerenciamento de Categorias

**Feature**: `001-gerenciamento-categorias` | **Date**: 2026-12-01

## Enum: TipoMovimentacao

Valores fechados: `RECEITA`, `DESPESA`. Usado tanto por `Categoria` quanto por `Movimentacao`
(mesmo vocabulário da Constituição). Persistido como texto (`VARCHAR(10)` + `CHECK`).

## Entity: Categoria (tabela `categoria`)

| Campo | Tipo (domínio) | Coluna | Regras |
|---|---|---|---|
| id | Long | `id BIGINT GENERATED ALWAYS AS IDENTITY` PK | gerado pelo sistema (FR-002) |
| nome | String | `nome VARCHAR(100) NOT NULL` | obrigatório, não vazio/só espaços, sem espaços nas pontas, ≤ 100 (FR-003, FR-004, FR-007) |
| nomeNormalizado | String | `nome_normalizado VARCHAR(100) NOT NULL` | derivado de `nome` (ver R3); nunca recebido do cliente |
| tipo | TipoMovimentacao | `tipo VARCHAR(10) NOT NULL CHECK (tipo IN ('RECEITA','DESPESA'))` | obrigatório; imutável após criação (FR-006, FR-012) |
| descricao | String (opcional) | `descricao VARCHAR(255) NULL` | trim; vazio/só espaços → `null`; ≤ 255 (FR-004, FR-007) |

**Restrições**:
- `UNIQUE (nome_normalizado, tipo)` — RN03/FR-005 (inclusive sob concorrência).
- `tipo` mapeado com `updatable = false` no JPA, reforçando a imutabilidade.

**Normalização** (`NomeNormalizador`): `trim` → NFD → remove `\p{M}` → `toLowerCase(Locale.ROOT)`.
Ex.: `"  Saúde "` → `nome = "Saúde"`, `nomeNormalizado = "saude"`.

**Ordenação padrão**: `nome_normalizado ASC, nome ASC, id ASC`.

**Compatibilidade de tipo** (FR-017, RN05/RN06): `aceita(TipoMovimentacao t)` retorna `true`
somente quando `t == tipo`; será usado pelo serviço de movimentações em entrega futura.

## Entity: Movimentacao (tabela `movimentacao`) — estrutura mínima (FR-022)

| Campo | Tipo (domínio) | Coluna | Regras |
|---|---|---|---|
| id | Long | `id BIGINT GENERATED ALWAYS AS IDENTITY` PK | — |
| descricao | String | `descricao VARCHAR(255) NOT NULL` | obrigatória |
| valor | BigDecimal | `valor NUMERIC(15,2) NOT NULL CHECK (valor > 0)` | sempre positivo (Constituição) |
| data | LocalDate | `data DATE NOT NULL` | — |
| tipo | TipoMovimentacao | `tipo VARCHAR(10) NOT NULL CHECK (...)` | — |
| categoria | Categoria (N:1) | `categoria_id BIGINT NOT NULL REFERENCES categoria(id) ON DELETE RESTRICT` | obrigatória |

- Índice `idx_movimentacao_categoria_id (categoria_id)` para a verificação de uso.
- Sem endpoints, telas ou serviço de cadastro nesta entrega; apenas entidade + repositório
  (`existsByCategoriaId`). A compatibilidade de tipo categoria ↔ movimentação (RN05/RN06) será
  validada pelo serviço de movimentações em entrega futura.

## Relacionamentos

```text
Categoria 1 ──── 0..N Movimentacao
          (FK categoria_id, ON DELETE RESTRICT)
```

## Ciclo de vida da Categoria

```text
[não existe] --cadastrar (válida, não duplicada)--> [ativa]
[ativa] --alterar nome/descrição (válidos, não duplicados)--> [ativa]
[ativa] --excluir (sem movimentações)--> [removida definitivamente]
[ativa] --excluir (com movimentações)--> [ativa]  (409 CATEGORIA_EM_USO)
[ativa] --alterar tipo--> [ativa]  (400 TIPO_IMUTAVEL)
```

## Migrações Flyway

- `V1__cria_tabela_categoria.sql`
- `V2__cria_tabela_movimentacao.sql`
