# Quickstart: validação do Gerenciamento de Movimentações

**Feature**: `002-gerenciamento-movimentacoes`
Referências: [contrato da API](./contracts/movimentacoes-api.yaml) ·
[contrato de UI](./contracts/ui-rotas.md) · [modelo de dados](./data-model.md)

## Pré-requisitos

Os mesmos da funcionalidade 001 (JDK 21+, Node 20.19+, Docker). Banco e aplicação sobem como em
[quickstart da 001](../001-gerenciamento-categorias/quickstart.md) — o Flyway aplica `V3`
automaticamente.

## 1. Testes automatizados

```bash
cd backend && ./mvnw verify            # inclui a suíte da 001 (regressão)
cd frontend && npm test -- --run && npm run build
```

Esperado: todos aprovados; os `Movimentacao*IT` cobrem os 16 critérios de aceitação (SC-006).

## 2. Massa de dados

Crie as categorias pela API da 001 e guarde os ids:

| Categoria | Tipo |
|---|---|
| Salário | RECEITA (`$REC`) |
| Alimentação | DESPESA (`$DES`) |

## 3. Roteiro manual pela API

| # | Requisição | Resultado esperado | Critério |
|---|---|---|---|
| 1 | `POST /api/movimentacoes` `{"descricao":"Salário de novembro","valor":5000.00,"data":"2026-11-05","tipo":"RECEITA","categoriaId":$REC}` | `201` + `Location` | 1 |
| 2 | `POST` `{"descricao":"Freela","valor":800.50,"data":"2026-11-20","tipo":"RECEITA","categoriaId":$REC}` | `201` | 1 |
| 3 | `POST` `{"descricao":"Supermercado","valor":350.75,"data":"2026-11-10","tipo":"DESPESA","categoriaId":$DES}` | `201` | 2 |
| 4 | `POST` `{"descricao":"Aluguel","valor":1200.00,"data":"2026-11-01","tipo":"DESPESA","categoriaId":$DES}` | `201` | 2 |
| 5 | `POST` `{"descricao":"Lanche","valor":99.90,"data":"2026-10-31","tipo":"DESPESA","categoriaId":$DES}` | `201` (retroativa) | RN11 |
| 6 | `POST` com `"valor":0` e depois `"valor":-10` | `400 VALIDACAO`, campo `valor` | 3 |
| 7 | `POST` com `"valor":10.555` | `400 VALIDACAO` (casas decimais) | edge |
| 8 | `POST` com `"categoriaId":999999` | `400 CATEGORIA_NAO_ENCONTRADA` | 4 |
| 9 | `POST` RECEITA com `"categoriaId":$DES` | `400 CATEGORIA_INCOMPATIVEL` | 5 |
| 10 | `GET /api/movimentacoes` | 5 itens: 20/11, 10/11, 05/11, 01/11, 31/10 | 6 |
| 11 | `GET /api/movimentacoes/{id do passo 3}` | `200` com `categoriaNome: "Alimentação"` | 7 |
| 12 | `GET /api/movimentacoes?tipo=DESPESA` | 3 despesas | 10 |
| 13 | `GET /api/movimentacoes?categoriaId=$REC` | 2 receitas | 11 |
| 14 | `GET /api/movimentacoes?dataInicio=2026-11-01&dataFim=2026-11-30` | 4 itens (sem o de 31/10) | 12 |
| 15 | `GET …?dataInicio=2026-12-01&dataFim=2026-11-01` | `400 PERIODO_INVALIDO` | edge |
| 16 | `GET /api/movimentacoes/resumo?dataInicio=2026-11-01&dataFim=2026-11-30` | `5800.50 / 1550.75 / 4249.75` | 13, 14, 15 |
| 17 | `GET …/resumo?dataInicio=2030-01-01&dataFim=2030-01-31` | `0 / 0 / 0` (nunca `null`) | US3/AC3 |
| 18 | `PUT /api/movimentacoes/{id 3}` com `"valor":420.00` (demais iguais) | `200`; resumo de nov. → despesas `1620.00`, saldo `4180.50` | 8, 16 |
| 19 | `DELETE /api/movimentacoes/{id 2}` | `204`; resumo de nov. → receitas `5000.00`, saldo `3380.00` | 9, 16 |
| 20 | `DELETE /api/categorias/$DES` | `409 CATEGORIA_EM_USO` (regra da 001 preservada) | FR-026 |

## 4. Roteiro manual pela interface (`http://localhost:5173`)

1. A página inicial abre em **Movimentações**, com o mês corrente aplicado e o resumo no topo.
2. **Nova movimentação**: escolha Despesa → a lista de categorias mostra só despesas; troque para
   Receita → a categoria é limpa. Tente salvar com valor `0` → mensagem no campo.
3. Registre uma despesa com valor `1.234,56` → aparece na lista como `- R$ 1.234,56` e o resumo
   é atualizado.
4. Filtre por período de novembro, tipo e categoria; confira a URL e que o resumo **não** muda ao
   filtrar tipo/categoria. Clique em "Todo o período".
5. Edite uma movimentação mudando o valor e veja o resumo mudar; exclua com confirmação.
6. Largura de 360 px: sem rolagem horizontal; lista em cartões.
