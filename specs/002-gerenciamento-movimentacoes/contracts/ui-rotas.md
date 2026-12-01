# Contrato de UI: Telas de Movimentações

**Feature**: `002-gerenciamento-movimentacoes` | Consome: [movimentacoes-api.yaml](./movimentacoes-api.yaml)
e `GET /api/categorias?tipo=` (API da 001)

## Rotas (React Router)

| Rota | Tela | Chamadas à API |
|---|---|---|
| `/` | redireciona para `/movimentacoes` (antes: `/categorias`) | — |
| `/movimentacoes` | Listagem + filtros + resumo do período | `GET /api/movimentacoes?…`, `GET /api/movimentacoes/resumo?…`, `GET /api/categorias` |
| `/movimentacoes/nova` | Formulário de registro | `GET /api/categorias?tipo=`, `POST /api/movimentacoes` |
| `/movimentacoes/:id/editar` | Formulário de edição | `GET /api/movimentacoes/{id}`, `GET /api/categorias?tipo=`, `PUT /api/movimentacoes/{id}` |
| `/categorias…` | Telas da 001, inalteradas | — |

Navegação no cabeçalho (`Layout`): **Movimentações** | **Categorias**, com o item ativo destacado.

## Estado na URL (FR-023, Clarification Q2)

`/movimentacoes?tipo=DESPESA&categoriaId=2&dataInicio=2026-11-01&dataFim=2026-11-30`

- Sem nenhum parâmetro: aplica o mês corrente (`dataInicio` = dia 1º, `dataFim` = último dia).
- Ação "Todo o período" grava `?periodo=todos` (sem datas) para não reaplicar o mês corrente.
- Lista recebe todos os filtros; o resumo recebe **somente** `dataInicio`/`dataFim` (Clarification Q1).

## Comportamentos obrigatórios

- **Resumo do período** (topo da listagem): três cartões — Receitas, Despesas, Saldo — em
  `R$ 1.234,56`; saldo negativo com cor e sinal (`-R$ 120,00`); legenda com o período exibido
  ("01/11/2026 a 30/11/2026" ou "Todo o período").
- **Filtros**: período (data inicial e final), tipo (Todos/Receitas/Despesas), categoria (lista
  de todas as categorias; quando um tipo está selecionado, apenas as daquele tipo); botão
  "Limpar filtros" volta ao mês corrente.
- **Listagem**: data `DD/MM/AAAA`, descrição, categoria, badge de tipo (cor + rótulo) e valor com
  sinal (`+ R$ 5.000,00` receita, `- R$ 350,75` despesa — hífen comum, FR-019); ações Editar e Excluir; mensagem
  "Nenhuma movimentação encontrada." quando vazia; estados de carregamento e erro; tabela em
  telas ≥ 1024 px e cartões abaixo disso (ajustado na implementação: com seis colunas, 768 px
  espremia a descrição).
- **Exclusão**: `ConfirmacaoDialog` ("Deseja excluir a movimentação "{descrição}" de {valor}?");
  após sucesso, recarrega lista e resumo e exibe "Movimentação excluída com sucesso.".
- **Formulário (registro e edição)**: campos tipo (Receita/Despesa), categoria (select com as
  categorias do tipo escolhido, carregadas da API), descrição, valor (texto com vírgula decimal,
  ex.: `1.234,56`), data (padrão hoje no registro). Ao trocar o tipo, recarrega as categorias e
  limpa a categoria incompatível (FR-022). Sem categorias do tipo: aviso "Cadastre uma categoria
  de {tipo} antes de registrar." com link para `/categorias/nova`. Validação no cliente com as
  mesmas mensagens do backend; `erros[]` exibidos junto ao campo; demais `detail` no topo.
  Sucesso no **registro** → exibe "Movimentação registrada com sucesso." com data, descrição,
  categoria, tipo e valor da movimentação criada e as ações "Registrar outra" (limpa o
  formulário) e "Ver movimentações" (volta para `/movimentacoes` preservando os filtros
  anteriores). Sucesso na **edição** → volta para `/movimentacoes` preservando os filtros, com
  "Movimentação atualizada com sucesso.".
- **Edição de movimentação inexistente** (`404`): "Movimentação não encontrada" + link para a listagem.
- **Responsividade**: sem rolagem horizontal a partir de 360 px (SC-007).
- **Idioma e formatos**: pt-BR, `R$` e `DD/MM/AAAA` (FR-019).
