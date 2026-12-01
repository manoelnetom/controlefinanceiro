# Meu Controle Financeiro

Aplicação web para gerenciamento de finanças pessoais, desenvolvida de forma didática com
Spec-Driven Development (GitHub Spec Kit). Funcionalidades entregues:

1. **Gerenciamento de categorias** de receitas e despesas.
2. **Gerenciamento de movimentações financeiras**: registro, consulta com filtros (tipo,
   categoria e período) e resumo do período (receitas, despesas e saldo). É a página inicial.

- Constituição do projeto: [.specify/memory/constitution.md](.specify/memory/constitution.md)
- Especificações, planos e tarefas: [specs/001-gerenciamento-categorias/](specs/001-gerenciamento-categorias/) ·
  [specs/002-gerenciamento-movimentacoes/](specs/002-gerenciamento-movimentacoes/)

## Estrutura

```text
backend/            API REST — Java 21, Spring Boot 4, Spring Data JPA, Flyway, PostgreSQL
frontend/           Interface web — React, JavaScript, React Router, Axios (Vite)
docker-compose.yml  Banco PostgreSQL 17 para desenvolvimento
specs/              Especificações (Spec Kit)
```

## Pré-requisitos

- JDK 21 ou superior
- Node.js 20.19+ (ou 22.12+)
- Docker em execução (banco de desenvolvimento e testes de integração com Testcontainers)

## Como executar

```bash
# 1. Banco de dados (porta 5432; use POSTGRES_PORT=55432 se a 5432 estiver ocupada)
docker compose up -d postgres

# 2. Backend — http://localhost:8080 (o Flyway cria as tabelas)
cd backend
./mvnw spring-boot:run
# Banco em outra porta? SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:55432/controlefinanceiro ./mvnw spring-boot:run

# 3. Frontend — http://localhost:5173
cd frontend
cp .env.example .env        # VITE_API_URL=http://localhost:8080
npm install
npm run dev
```

## Testes

```bash
cd backend && ./mvnw verify                 # unitários (JUnit/Mockito) + integração (Testcontainers)
cd frontend && npm test -- --run            # Vitest + React Testing Library
cd frontend && npm run build && npm run lint
```

## API de categorias

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/api/categorias[?tipo=RECEITA\|DESPESA]` | Lista (ordem alfabética) com filtro opcional |
| `GET` | `/api/categorias/{id}` | Consulta por identificador |
| `POST` | `/api/categorias` | Cadastra (`nome`, `tipo`, `descricao` opcional) |
| `PUT` | `/api/categorias/{id}` | Altera nome e descrição (o tipo é imutável) |
| `DELETE` | `/api/categorias/{id}` | Exclui, se não houver movimentações associadas |

Erros seguem o formato Problem Details (RFC 9457) com mensagens em português e o campo `codigo`.
Contrato completo: [contracts/categorias-api.yaml](specs/001-gerenciamento-categorias/contracts/categorias-api.yaml).

## API de movimentações

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/api/movimentacoes[?tipo=&categoriaId=&dataInicio=&dataFim=]` | Lista (data mais recente primeiro) com filtros opcionais e combináveis |
| `GET` | `/api/movimentacoes/{id}` | Consulta por identificador |
| `POST` | `/api/movimentacoes` | Registra (`descricao`, `valor`, `data`, `tipo`, `categoriaId`) |
| `PUT` | `/api/movimentacoes/{id}` | Altera todos os dados |
| `DELETE` | `/api/movimentacoes/{id}` | Exclui definitivamente |
| `GET` | `/api/movimentacoes/resumo[?dataInicio=&dataFim=]` | Total de receitas, total de despesas e saldo do período |

Datas em `AAAA-MM-DD`; valores com até 2 casas decimais, sempre maiores que zero; a categoria
deve existir e ter o mesmo tipo da movimentação. Contrato completo:
[contracts/movimentacoes-api.yaml](specs/002-gerenciamento-movimentacoes/contracts/movimentacoes-api.yaml).

Roteiros de validação ponta a ponta: [categorias](specs/001-gerenciamento-categorias/quickstart.md) ·
[movimentações](specs/002-gerenciamento-movimentacoes/quickstart.md).
