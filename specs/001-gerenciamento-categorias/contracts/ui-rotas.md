# Contrato de UI: Telas de Categorias

**Feature**: `001-gerenciamento-categorias` | Consome: [categorias-api.yaml](./categorias-api.yaml)

## Rotas (React Router)

| Rota | Tela | Chamadas à API |
|---|---|---|
| `/` | redireciona para `/categorias` | — |
| `/categorias` | Listagem + filtro por tipo | `GET /api/categorias[?tipo=]` |
| `/categorias/nova` | Formulário de cadastro | `POST /api/categorias` |
| `/categorias/:id/editar` | Formulário de edição | `GET /api/categorias/{id}`, `PUT /api/categorias/{id}` |
| `*` | Página "não encontrada" | — |

O filtro da listagem é refletido na URL (`/categorias?tipo=DESPESA`), permitindo recarregar a página
mantendo o filtro.

## Comportamentos obrigatórios

- **Listagem**: exibe nome, tipo (com indicação visual distinta para RECEITA/DESPESA) e descrição;
  filtro com opções "Todas", "Receitas", "Despesas"; mensagem "Nenhuma categoria cadastrada"
  quando vazia; ações Editar e Excluir em cada item; estados de carregamento e erro.
- **Exclusão**: confirmação antes de enviar (FR-014); em `409 CATEGORIA_EM_USO` ou `404`, exibe o
  `detail` retornado; após sucesso, remove o item da lista e exibe mensagem de sucesso.
- **Cadastro**: campos nome (obrigatório, máx. 100), tipo (RECEITA/DESPESA, obrigatório),
  descrição (opcional, máx. 255). Validação no cliente com as mesmas mensagens do backend; erros
  do backend (`erros[]`) exibidos junto ao campo correspondente; `409` exibido no topo do
  formulário. Após sucesso, exibe "Categoria cadastrada com sucesso." com nome, tipo e descrição
  da categoria criada e as ações "Cadastrar outra" (limpa o formulário) e "Ver categorias"
  (link para `/categorias`).
- **Edição**: mesmo formulário, com o tipo exibido como somente leitura (não editável); `404` exibe
  "Categoria não encontrada" com link para a listagem.
- **Responsividade**: utilizável sem rolagem horizontal a partir de 360 px (SC-007); em telas
  estreitas, a tabela vira lista de cartões.
- **Idioma**: todos os textos em português do Brasil.
