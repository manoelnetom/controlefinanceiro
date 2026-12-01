# Quickstart: validação do Dashboard Financeiro

**Feature**: `003-dashboard-financeiro`
Referências: [contrato da API](./contracts/dashboard-api.yaml) · [contrato de UI](./contracts/ui-rotas.md) ·
[modelo de dados](./data-model.md)

## Pré-requisitos

Os mesmos das funcionalidades 001/002 ([quickstart da 002](../002-gerenciamento-movimentacoes/quickstart.md)).
Nenhuma migração nova.

## 1. Testes automatizados

```bash
cd backend && ./mvnw verify          # 001 + 002 (regressão) + 003
cd frontend && npm test -- --run && npm run build && npx oxlint
```

## 2. Massa de dados (via API da 001/002)

Categorias: Salário (RECEITA), Alimentação (DESPESA), Moradia (DESPESA) e mais 5 categorias de
DESPESA (A, B, C, D, E) para testar "Outras".

| Mês | Movimentações |
|---|---|
| 2026-10 | Salário 5000.00; Alimentação 240.60; Moradia 1000.00 |
| 2026-11 | Salário 5000.00 e 800.50; Alimentação 350.75; Moradia 1200.00 |
| 2026-06 | Salário 4000.00 |

## 3. Roteiro pela API

| # | Requisição | Resultado esperado | Ref. |
|---|---|---|---|
| 1 | `GET /api/dashboard/indicadores?mes=2026-11` | receitas 5800.50 (ant. 5000.00, +16.0, favorável); despesas 1550.75 (ant. 1240.60, +25.0, desfavorável); saldo 4249.75, diferença +490.35 | US1/AC1–2 |
| 2 | `GET /api/movimentacoes/resumo?dataInicio=2026-11-01&dataFim=2026-11-30` | mesmos valores do passo 1 (atual) | SC-002 |
| 3 | `GET /api/dashboard/indicadores?mes=2026-06` | receitas 4000.00 e despesas 0 com `variacaoPercentual: null` (maio vazio → sem base de comparação) | US1/AC3 |
| 4 | `GET /api/dashboard/indicadores?mes=2030-01` | zeros em tudo | US1/AC5 |
| 5 | `GET /api/dashboard/evolucao?mes=2026-11` | 6 meses: 2026-06 … 2026-11; julho a setembro com zero; junho receitas 4000.00 | US3/AC1 |
| 6 | `GET /api/dashboard/despesas-por-categoria?mes=2026-11` | Moradia 1200.00 (77.4), Alimentação 350.75 (22.6); soma 1550.75 / 100.0 | US3/AC2 |
| 7 | Excluir a despesa de Moradia de novembro e repetir os passos 1 e 6 (antes do passo 8, para os totais esperados valerem) | despesas 350.75; composição sem Moradia | SC-005 |
| 8 | Registrar 1 despesa em novembro para cada categoria A–E e repetir o passo 6 | 6 categorias com despesa (Alimentação + A–E) → 5 itens + "Outras" (quantidadeAgrupada 1); Σ valor = totalDespesas; Σ percentual = 100.0 | FR-007 |
| 9 | `GET /api/movimentacoes?dataInicio=2026-11-01&dataFim=2026-11-30&limite=5` | 5 itens, mais recentes primeiro | US4/AC1 |
| 10 | `GET /api/movimentacoes?limite=0` | `400 VALIDACAO` | R4 |
| 11 | `GET /api/dashboard/indicadores?mes=2026-13` | `400 REQUISICAO_INVALIDA` | R7 |

## 4. Roteiro pela interface (`http://localhost:5173`)

1. A página inicial abre no **Dashboard** do mês corrente; a navegação mostra Dashboard |
   Movimentações | Categorias.
2. `?mes=2026-11`: confira cartões, setas/percentuais, rótulos favorável/desfavorável.
3. "Mês anterior" / "Próximo mês" / seletores mês e ano / "Mês atual": a URL e todos os blocos mudam.
4. Clique em uma categoria na composição → Movimentações filtradas por categoria e mês.
5. "Ver todas" nas últimas movimentações → Movimentações do mês.
6. Abra `?mes=2026-13` → dashboard do mês corrente, sem erro.
7. Exclua uma movimentação em Movimentações e volte ao Dashboard → valores atualizados.
8. 360 px: indicadores visíveis sem rolar; evolução em tabela; sem rolagem horizontal.
