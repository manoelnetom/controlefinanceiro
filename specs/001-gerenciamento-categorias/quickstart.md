# Quickstart: validação do Gerenciamento de Categorias

**Feature**: `001-gerenciamento-categorias`
Referências: [contrato da API](./contracts/categorias-api.yaml) ·
[contrato de UI](./contracts/ui-rotas.md) · [modelo de dados](./data-model.md)

## Pré-requisitos

- JDK 21+ (`java -version`), Node.js 20+ (`node -v`), Docker em execução (`docker info`).

## 1. Subir o banco

```bash
docker compose up -d postgres        # na raiz do repositório (POSTGRES_PORT=55432 se a 5432 estiver ocupada)
```

Esperado: container `postgres` saudável na porta 5432 (banco `controlefinanceiro`).

## 2. Testes automatizados

```bash
cd backend && ./mvnw verify          # unitários + integração (Testcontainers)
cd frontend && npm install && npm test -- --run
```

Esperado: todos os testes aprovados. Os testes de integração cobrem os 10 critérios de aceitação
(SC-006); o critério 10 insere uma movimentação diretamente no banco antes de tentar excluir.

## 3. Subir a aplicação

```bash
cd backend && ./mvnw spring-boot:run     # http://localhost:8080 (Flyway cria as tabelas)
cd frontend && npm run dev               # http://localhost:5173
```

## 4. Roteiro manual pela API

| # | Requisição | Resultado esperado | Critério |
|---|---|---|---|
| 1 | `POST /api/categorias` `{"nome":"Salário","tipo":"RECEITA"}` | `201` + `Location` | 1 |
| 2 | `POST /api/categorias` `{"nome":"Alimentação","tipo":"DESPESA","descricao":"Mercado"}` | `201` | 2 |
| 3 | `POST /api/categorias` `{"nome":"   ","tipo":"DESPESA"}` | `400`, `codigo=VALIDACAO`, erro no campo `nome` | 3 |
| 4 | `POST /api/categorias` `{"nome":" alimentacao ","tipo":"DESPESA"}` | `409`, `codigo=CATEGORIA_DUPLICADA` | 4 |
| 5 | `POST /api/categorias` `{"nome":"Alimentação","tipo":"RECEITA"}` | `201` (tipo diferente) | RN03 |
| 6 | `GET /api/categorias` | `200`, 3 itens em ordem alfabética | 5 |
| 7 | `GET /api/categorias/{id do item 1}` | `200` com nome, tipo, descrição | 6 |
| 8 | `GET /api/categorias/999999` | `404`, `codigo=CATEGORIA_NAO_ENCONTRADA` | FR-015 |
| 9 | `PUT /api/categorias/{id 2}` `{"nome":"Supermercado","descricao":"Compras"}` | `200` com novos valores | 7 |
| 10 | `PUT /api/categorias/{id 2}` `{"nome":"Supermercado","tipo":"RECEITA"}` | `400`, `codigo=TIPO_IMUTAVEL` | FR-012 |
| 11 | `GET /api/categorias?tipo=DESPESA` | `200`, só despesas | 8 |
| 12 | `GET /api/categorias?tipo=XYZ` | `400`, `codigo=TIPO_INVALIDO` | Edge case |
| 13 | `DELETE /api/categorias/{id 5}` | `204`; depois `GET` → `404` | 9 |
| 14 | Inserir movimentação para a categoria 2 (SQL abaixo) e `DELETE /api/categorias/{id 2}` | `409`, `codigo=CATEGORIA_EM_USO` | 10 |

SQL do passo 14 (não há tela nem endpoint de movimentações nesta entrega):

```bash
docker compose exec postgres psql -U controlefinanceiro -d controlefinanceiro -c \
  "INSERT INTO movimentacao (descricao, valor, data, tipo, categoria_id) VALUES ('Feira', 50.00, CURRENT_DATE, 'DESPESA', <id>);"
```

## 5. Roteiro manual pela interface

1. Abrir `http://localhost:5173` → redireciona para `/categorias`.
2. Cadastrar uma receita e uma despesa; tentar salvar sem nome → mensagem
   "O nome da categoria é obrigatório." junto ao campo.
3. Filtrar por Receitas/Despesas e conferir a URL (`?tipo=`).
4. Editar uma categoria: o tipo aparece somente leitura; salvar nome/descrição novos.
5. Excluir uma categoria sem uso (confirmar) e uma em uso (mensagem do backend exibida).
6. Reduzir a janela para 360 px de largura: sem rolagem horizontal; lista em cartões.
