# Meu Controle Financeiro

Aplicação web para gerenciamento de finanças pessoais, desenvolvida de forma didática com
Spec-Driven Development (GitHub Spec Kit). Funcionalidades entregues:

1. **Gerenciamento de categorias** de receitas e despesas.
2. **Gerenciamento de movimentações financeiras**: registro, consulta com filtros (tipo,
   categoria e período) e resumo do período (receitas, despesas e saldo).
3. **Dashboard financeiro** (página inicial): indicadores do mês com comparação ao mês anterior,
   evolução dos últimos 6 meses, despesas por categoria e últimas movimentações.
4. **Relatórios financeiros**: qualquer intervalo de datas (com atalhos), filtros por tipo e
   categoria, resumo com quantidades, receitas e despesas por categoria, comparação entre
   períodos, detalhamento paginado e exportação em CSV (por seção) e PDF (com gráficos).

- Constituição do projeto: [.specify/memory/constitution.md](.specify/memory/constitution.md)
- Especificações, planos e tarefas: [specs/001-gerenciamento-categorias/](specs/001-gerenciamento-categorias/) ·
  [specs/002-gerenciamento-movimentacoes/](specs/002-gerenciamento-movimentacoes/) ·
  [specs/003-dashboard-financeiro/](specs/003-dashboard-financeiro/) ·
  [specs/004-relatorios-financeiros/](specs/004-relatorios-financeiros/)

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
| `GET` | `/api/movimentacoes[?tipo=&categoriaId=&dataInicio=&dataFim=&limite=]` | Lista (data mais recente primeiro) com filtros opcionais e combináveis; `limite` (1–50) é opcional |
| `GET` | `/api/movimentacoes/{id}` | Consulta por identificador |
| `POST` | `/api/movimentacoes` | Registra (`descricao`, `valor`, `data`, `tipo`, `categoriaId`) |
| `PUT` | `/api/movimentacoes/{id}` | Altera todos os dados |
| `DELETE` | `/api/movimentacoes/{id}` | Exclui definitivamente |
| `GET` | `/api/movimentacoes/resumo[?dataInicio=&dataFim=]` | Total de receitas, total de despesas e saldo do período |

Datas em `AAAA-MM-DD`; valores com até 2 casas decimais, sempre maiores que zero; a categoria
deve existir e ter o mesmo tipo da movimentação. Contrato completo:
[contracts/movimentacoes-api.yaml](specs/002-gerenciamento-movimentacoes/contracts/movimentacoes-api.yaml).

## API do dashboard

Todos os endpoints recebem `?mes=AAAA-MM` (ausente = mês corrente) e só leem dados.

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/api/dashboard/indicadores` | Receitas, despesas e saldo do mês, com variação em relação ao mês anterior |
| `GET` | `/api/dashboard/evolucao` | Receitas, despesas e saldo dos 6 meses terminando no mês |
| `GET` | `/api/dashboard/despesas-por-categoria` | Até 5 categorias + "Outras", com valor e percentual (soma 100,0%) |

Contrato completo: [contracts/dashboard-api.yaml](specs/003-dashboard-financeiro/contracts/dashboard-api.yaml).

## API de relatórios

Todos os endpoints exigem `dataInicio` e `dataFim` (AAAA-MM-DD, inclusivas) e aceitam `tipo`
(`RECEITA`/`DESPESA`) e `categoriaId`; os filtros valem para todas as seções e exportações.

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/api/relatorios/resumo` | Totais, saldo e quantidades de receitas e despesas |
| `GET` | `/api/relatorios/categorias` | Todas as categorias por tipo: valor, quantidade e percentual (soma 100,0%) |
| `GET` | `/api/relatorios/comparacao` | Compara com `referenciaInicio`/`referenciaFim` (ausentes = período anterior de mesma duração) |
| `GET` | `/api/relatorios/movimentacoes` | Detalhamento paginado (`pagina`, 50 por página) |
| `GET` | `/api/relatorios/exportacao.csv` | CSV de uma seção (`secao=resumo\|categorias\|movimentacoes`): UTF-8 com BOM, `;`, vírgula decimal |
| `GET` | `/api/relatorios/exportacao.pdf` | PDF A4 com tabelas e gráficos (comparação incluída quando a referência é informada) |

O PDF é gerado com [OpenPDF](https://github.com/LibrePDF/OpenPDF) — única dependência adicionada
pela 004, justificada no [plano](specs/004-relatorios-financeiros/plan.md#complexity-tracking).
Contrato completo: [contracts/relatorios-api.yaml](specs/004-relatorios-financeiros/contracts/relatorios-api.yaml).

Roteiros de validação ponta a ponta: [categorias](specs/001-gerenciamento-categorias/quickstart.md) ·
[movimentações](specs/002-gerenciamento-movimentacoes/quickstart.md) ·
[dashboard](specs/003-dashboard-financeiro/quickstart.md) ·
[relatórios](specs/004-relatorios-financeiros/quickstart.md).
