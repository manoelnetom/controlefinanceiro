# Quickstart: validação dos Relatórios Financeiros

**Feature**: `004-relatorios-financeiros`
Referências: [contrato da API](./contracts/relatorios-api.yaml) · [contrato de UI](./contracts/ui-rotas.md) ·
[modelo de dados](./data-model.md)

## Pré-requisitos

Os mesmos de 001–003. Nenhuma migração nova; uma dependência nova no backend (OpenPDF — research R8).

## 1. Testes automatizados

```bash
cd backend && ./mvnw verify          # 001–003 (regressão) + 004
cd frontend && npm test -- --run && npm run build && npx oxlint
```

## 2. Massa de dados

Categorias: Salário e Freelance (RECEITA); Moradia e Alimentação (DESPESA).

| Data | Descrição | Categoria | Valor |
|---|---|---|---|
| 05/10/2026 | Salário de outubro | Salário | 5000.00 |
| 02/10/2026 | Aluguel de outubro | Moradia | 1000.00 |
| 12/10/2026 | Feira | Alimentação | 240.60 |
| 05/11/2026 | Salário de novembro | Salário | 5000.00 |
| 20/11/2026 | Freela | Freelance | 800.50 |
| 01/11/2026 | Aluguel | Moradia | 1200.00 |
| 10/11/2026 | Supermercado | Alimentação | 200.75 |
| 18/11/2026 | Padaria; "café" | Alimentação | 150.00 |
| 31/12/2026 | Presentes | Alimentação | 99.90 |

## 3. Roteiro pela API

| # | Requisição | Esperado | Ref. |
|---|---|---|---|
| 1 | `GET /api/relatorios/resumo?dataInicio=2026-10-15&dataFim=2026-11-30` | receitas 5800.50 (2), despesas 1550.75 (3), saldo 4249.75 | Crit. 1, 2 |
| 2 | `GET /api/movimentacoes/resumo?dataInicio=2026-10-15&dataFim=2026-11-30` | mesmos totais e saldo do passo 1 | SC-002 |
| 3 | `GET /api/relatorios/categorias?dataInicio=2026-11-01&dataFim=2026-11-30` | despesas: Moradia 1200.00 · 1 · 77.4; Alimentação 350.75 · 2 · 22.6 — receitas: Salário 86.2; Freelance 13.8 | Crit. 3, 4, 12 |
| 4 | `GET /api/relatorios/resumo?…11-01…11-30&tipo=DESPESA` | receitas 0 (0), despesas 1550.75 (3), saldo −1550.75 | Crit. 7 |
| 5 | `GET /api/relatorios/resumo?…11-01…11-30&categoriaId=<Alimentação>` | despesas 350.75 (2) | Crit. 7 |
| 6 | `GET /api/relatorios/comparacao?dataInicio=2026-11-01&dataFim=2026-11-30` | referência sugerida 2026-10-02 a 2026-10-31; receitas +800.50 (+16.0); despesas +310.15 (+25.0); saldo +490.35 (+13.0) | Crit. 5 |
| 7 | `GET /api/relatorios/comparacao?…&referenciaInicio=2030-01-01&referenciaFim=2030-01-31` | percentuais `null` (sem base), diferenças = valores do analisado | RN08 |
| 8 | `GET /api/relatorios/movimentacoes?dataInicio=2026-11-01&dataFim=2026-11-30&categoriaId=<Alimentação>` | 2 itens; totalItens 2; totalPaginas 1 | Crit. 6 |
| 9 | `GET /api/relatorios/exportacao.csv?secao=categorias&dataInicio=2026-11-01&dataFim=2026-11-30` | CSV com BOM, `;`, `1200,00`, `77,4`, mesmos valores do passo 3 | Crit. 8, 10 |
| 10 | `GET …/exportacao.csv?secao=movimentacoes&…` | linha `"Padaria; ""café"""` corretamente entre aspas | Edge |
| 11 | `GET /api/relatorios/exportacao.pdf?dataInicio=2026-11-01&dataFim=2026-11-30` | `application/pdf`; texto contém "Relatório financeiro", "01/11/2026 a 30/11/2026", "R$ 5.800,50", "Moradia", "77,4%" | Crit. 9, 10 |
| 12 | `GET /api/relatorios/resumo?dataInicio=2030-01-01&dataFim=2030-01-31` | zeros, quantidades 0 | Crit. 11 |
| 13 | `GET …/resumo?dataInicio=2026-12-01&dataFim=2026-11-01` | `400 PERIODO_INVALIDO` | RN02 |
| 14 | `GET …/resumo?dataFim=2026-11-30` | `400 VALIDACAO` (campo `dataInicio`, "A data inicial é obrigatória.") | FR-002 |
| 14a | `GET …/resumo?dataInicio=2026-11-01&dataFim=2026-11-30&tipo=XYZ` | `400 TIPO_INVALIDO` | FR-002 |
| 14b | `GET …/comparacao?dataInicio=2026-11-01&dataFim=2026-11-30&referenciaInicio=2026-10-01` | `400 VALIDACAO` (campo `referenciaFim`) | R9 |
| 15 | `GET …/exportacao.csv?secao=graficos&…` | `400 REQUISICAO_INVALIDA` | R9 |

## 4. Roteiro pela interface (`/relatorios`)

1. Navegação mostra "Relatórios"; a página abre no mês corrente.
2. Atalhos "Mês anterior", "Últimos 3 meses", "Este ano": as datas são preenchidas conforme a regra.
3. Período 01/11–30/11/2026: cartões, categorias (barras + tabela) e comparação com outubro.
4. Filtre Despesas e depois a categoria Alimentação: todas as seções mudam; URL reflete os filtros.
5. Clique em "Moradia" nas categorias: o detalhamento passa a mostrar só Moradia.
6. Exporte PDF e os três CSVs; abra o CSV numa planilha em português: acentos e valores corretos.
7. Dashboard → "Ver relatório do mês" abre `/relatorios` com o mês do dashboard.
8. Largura de 360 px: sem rolagem horizontal da página.
