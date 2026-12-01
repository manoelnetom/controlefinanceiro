# Implementation Plan: Gerenciamento de Categorias

**Branch**: `001-gerenciamento-categorias` | **Date**: 2026-12-01 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/001-gerenciamento-categorias/spec.md`

**Note**: This template is filled in by the `/speckit-plan` command; its definition describes the execution workflow.

## Summary

Primeira entrega do Meu Controle Financeiro: CRUD de categorias financeiras (RECEITA/DESPESA) com
filtro por tipo, unicidade de nome por tipo ignorando acentos/maiúsculas/espaços, tipo imutável e
bloqueio de exclusão de categorias com movimentações. Backend Spring Boot em camadas
(controller → service → repository) expondo API REST com erros em Problem Details; PostgreSQL com
esquema Flyway, incluindo a tabela mínima `movimentacao` (sem telas) usada na verificação de uso;
frontend React + TypeScript com listagem, filtro, cadastro, edição e exclusão responsivos.
Detalhes das decisões em [research.md](./research.md).

## Technical Context

**Language/Version**: Backend Java 21 (release 21; JDK local 26) · Frontend TypeScript 5.x

**Primary Dependencies**: Spring Boot 4.1.x (spring-boot-starter-webmvc, -data-jpa, -validation,
-flyway), driver PostgreSQL, Testcontainers 2 · React 19, React Router 8, Axios, Vite 8

**Storage**: PostgreSQL 17 (Docker Compose), migrações Flyway

**Testing**: JUnit 5 + Mockito (unitários), `@SpringBootTest` + MockMvc + Testcontainers
PostgreSQL (integração) · Vitest + React Testing Library (frontend)

**Target Platform**: Servidor JVM (Linux/macOS) + navegadores modernos (desktop e mobile)

**Project Type**: Aplicação web (frontend e backend independentes)

**Performance Goals**: listagem/filtro em ≤ 1 s com até 500 categorias (SC-005)

**Constraints**: textos e mensagens em pt-BR; sem rolagem horizontal a partir de 360 px (SC-007);
sem autenticação; sem paginação

**Scale/Scope**: usuário único; dezenas a centenas de categorias; 3 telas, 5 endpoints

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio / Regra | Verificação | Status |
|---|---|---|
| I. Simplicidade e Clareza | Sem bibliotecas de UI, sem camadas extras (mapper/MapStruct, DDD); um único módulo Maven e um app Vite | ✅ |
| II. Orientado por Especificações | Spec aprovada e clarificada (3 decisões registradas); plano rastreia FR/RN | ✅ |
| III. Cliente-servidor em camadas | `frontend/` e `backend/` independentes; API REST; pacotes `controller`, `service`, `repository`; regras só no `CategoriaService` | ✅ |
| IV. Qualidade e testes | Unitários (service, normalizador) + integração (todos os endpoints, sucesso e erro) + testes de frontend | ✅ |
| V. Segurança e integridade | Bean Validation + regras de serviço; restrições UNIQUE/CHECK/FK; transações no service; Problem Details centralizado; códigos HTTP definidos (R5) | ✅ |
| VI. UX e padrões brasileiros | Mensagens pt-BR, responsivo; R$/datas não se aplicam a categorias (exibidos apenas em movimentações futuras) | ✅ |
| VII. Evolução incremental | Escopo limitado a categorias + tabela mínima de movimentações exigida pela clarificação | ✅ |
| Stack fixada | Java 21+, Spring Boot 4, Spring Web, Data JPA, Bean Validation, PostgreSQL, React, TS, React Router, Axios, JUnit/Mockito | ✅ |
| Restrições (seção 10) | Nenhuma integração bancária/pagamento/IA | ✅ |

**Adições à stack (não conflitantes, justificadas em research.md)**: Flyway (R2), Testcontainers
(R8), Vite + Vitest + React Testing Library (R9), Docker Compose para o banco (R2).

**Re-check pós-design (Phase 1)**: ✅ data-model, contratos e quickstart mantêm as regras acima;
nenhuma violação a justificar.

## Project Structure

### Documentation (this feature)

```text
specs/001-gerenciamento-categorias/
├── plan.md              # Este arquivo
├── research.md          # Phase 0
├── data-model.md        # Phase 1
├── quickstart.md        # Phase 1
├── contracts/
│   ├── categorias-api.yaml   # OpenAPI 3.1 dos endpoints
│   └── ui-rotas.md           # Rotas e comportamentos das telas
├── checklists/requirements.md
└── tasks.md             # Phase 2 (/speckit-tasks — ainda não criado)
```

### Source Code (repository root)

```text
docker-compose.yml                      # PostgreSQL 17

backend/
├── pom.xml
├── mvnw, .mvn/
└── src/
    ├── main/
    │   ├── java/br/com/controlefinanceiro/
    │   │   ├── ControleFinanceiroApplication.java
    │   │   ├── config/          # CorsConfig
    │   │   ├── controller/      # CategoriaController
    │   │   ├── dto/             # CategoriaCriacaoRequest, CategoriaAlteracaoRequest, CategoriaResponse
    │   │   ├── exception/       # RegraNegocioException + subclasses, GlobalExceptionHandler
    │   │   ├── model/           # Categoria, Movimentacao, TipoMovimentacao
    │   │   ├── repository/      # CategoriaRepository, MovimentacaoRepository
    │   │   ├── service/         # CategoriaService
    │   │   └── util/            # NomeNormalizador
    │   └── resources/
    │       ├── application.yml
    │       └── db/migration/    # V1__cria_tabela_categoria.sql, V2__cria_tabela_movimentacao.sql
    └── test/java/br/com/controlefinanceiro/
        ├── model/               # CategoriaTest
        ├── service/             # CategoriaService{Criacao,Consulta,Alteracao,Exclusao}Test (Mockito)
        ├── util/                # NomeNormalizadorTest
        ├── controller/          # Categoria{Criacao,Consulta,Alteracao,Exclusao,Concorrencia,Desempenho}IT
        ├── IntegrationTestBase.java   # base dos *IT (MockMvc + limpeza do banco)
        └── TestcontainersConfig.java

frontend/
├── package.json, vite.config.ts, tsconfig.json, index.html, .env.example (VITE_API_URL)
└── src/
    ├── main.tsx, App.tsx (rotas), index.css, setupTests.ts
    ├── api/             # http.ts (instância Axios), categoriaApi.ts
    ├── types/           # categoria.ts (TipoMovimentacao, Categoria, ...), problema.ts
    ├── pages/           # CategoriasPage, CategoriaFormPage, NaoEncontradaPage
    ├── components/      # Layout, CategoriaLista, CategoriaForm, FiltroTipo, ConfirmacaoDialog, Mensagem
    └── __tests__/       # CategoriaForm, CategoriaFormPage, CategoriasPage, ExclusaoCategoria (*.test.tsx)
```

**Structure Decision**: aplicação web com dois projetos independentes, `backend/` (Spring Boot,
pacotes por camada conforme a Constituição) e `frontend/` (React + Vite), mais `docker-compose.yml`
na raiz para o PostgreSQL. A organização por camada é a mais simples e didática para o tamanho atual.

## Complexity Tracking

Nenhuma violação da Constituição a justificar.
