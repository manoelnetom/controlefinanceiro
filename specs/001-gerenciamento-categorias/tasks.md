---

description: "Task list for feature 001-gerenciamento-categorias"
---

# Tasks: Gerenciamento de Categorias

**Input**: Design documents from `/specs/001-gerenciamento-categorias/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/categorias-api.yaml,
contracts/ui-rotas.md, quickstart.md

**Tests**: INCLUÍDOS. A Constituição (Princípio IV) exige testes unitários das regras de negócio,
testes de integração de todos os endpoints (sucesso e erro), e a spec exige que os 10 critérios de
aceitação sejam verificados por testes automatizados (SC-006). Escreva os testes de cada história
primeiro e confirme que falham antes de implementar.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (US1, US2, US3, US4)
- Include exact file paths in descriptions

## Path Conventions

- **Web app**: `backend/` (Spring Boot, Maven) e `frontend/` (React + Vite + TypeScript) na raiz.
- Pacote Java base: `br.com.controlefinanceiro` →
  `backend/src/main/java/br/com/controlefinanceiro/` e `backend/src/test/java/br/com/controlefinanceiro/`.
- Todas as mensagens ao usuário (backend e frontend) em português do Brasil.

## Mapeamento das histórias (spec.md)

| Story | Título | Prioridade | Endpoints / Telas |
|---|---|---|---|
| US1 | Cadastrar categorias de receita e de despesa | P1 🎯 MVP | `POST /api/categorias`, `/categorias/nova` |
| US2 | Consultar e filtrar categorias | P1 | `GET /api/categorias[?tipo=]`, `GET /api/categorias/{id}`, `/categorias` |
| US3 | Alterar nome e descrição | P2 | `PUT /api/categorias/{id}`, `/categorias/:id/editar` |
| US4 | Excluir categorias não utilizadas | P2 | `DELETE /api/categorias/{id}`, ação Excluir em `/categorias` |

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization and basic structure

- [X] T001 Create `docker-compose.yml` at the repository root with service `postgres` (image `postgres:17`), env `POSTGRES_DB=controlefinanceiro`, `POSTGRES_USER=controlefinanceiro`, `POSTGRES_PASSWORD=controlefinanceiro`, port `5432:5432`, named volume `pgdata`, and a `pg_isready` healthcheck
- [X] T002 Create the backend Maven project in `backend/pom.xml` (groupId `br.com.controlefinanceiro`, artifactId `controlefinanceiro-backend`, parent `spring-boot-starter-parent` 4.0.x, `java.version`/`maven.compiler.release` = 21) with dependencies `spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `spring-boot-starter-flyway`, `flyway-database-postgresql`, `postgresql` (runtime), and test dependencies `spring-boot-starter-test`, `spring-boot-starter-webmvc-test`, `spring-boot-testcontainers`, `org.testcontainers:postgresql`, `org.testcontainers:junit-jupiter`; configure `maven-failsafe-plugin` to run `*IT.java`; add the Maven Wrapper (`backend/mvnw`, `backend/mvnw.cmd`, `backend/.mvn/wrapper/`)
- [X] T003 Create the Spring Boot entry point `backend/src/main/java/br/com/controlefinanceiro/ControleFinanceiroApplication.java`
- [X] T004 [P] Create `backend/src/main/resources/application.yml` with datasource `jdbc:postgresql://localhost:5432/controlefinanceiro` (user/password `controlefinanceiro`), `spring.jpa.hibernate.ddl-auto: validate`, `spring.jpa.open-in-view: false`, `spring.flyway.enabled: true`, `server.port: 8080`, and `app.cors.allowed-origins: http://localhost:5173`
- [X] T005 [P] Scaffold the frontend with Vite (React + TypeScript) in `frontend/` (`package.json`, `vite.config.ts`, `tsconfig.json`, `index.html`, `src/main.tsx`), add dependencies `react-router` (v7) and `axios`, dev dependencies `vitest`, `jsdom`, `@testing-library/react`, `@testing-library/user-event`, `@testing-library/jest-dom`; configure `test` in `frontend/vite.config.ts` (`environment: 'jsdom'`, `setupFiles: './src/setupTests.ts'`) and create `frontend/src/setupTests.ts` importing `@testing-library/jest-dom/vitest`; add script `"test": "vitest"`
- [X] T006 [P] Create `frontend/.env.example` with `VITE_API_URL=http://localhost:8080` and add `.gitignore` files for `backend/` (`target/`) and `frontend/` (`node_modules/`, `dist/`, `.env`)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core infrastructure that MUST be complete before ANY user story can be implemented

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

### Banco de dados e domínio

- [X] T007 Create Flyway migration `backend/src/main/resources/db/migration/V1__cria_tabela_categoria.sql`: table `categoria` with `id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY`, `nome VARCHAR(100) NOT NULL`, `nome_normalizado VARCHAR(100) NOT NULL`, `tipo VARCHAR(10) NOT NULL CHECK (tipo IN ('RECEITA','DESPESA'))`, `descricao VARCHAR(255) NULL`, and constraint `uk_categoria_nome_normalizado_tipo UNIQUE (nome_normalizado, tipo)`
- [X] T008 Create Flyway migration `backend/src/main/resources/db/migration/V2__cria_tabela_movimentacao.sql`: table `movimentacao` with `id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY`, `descricao VARCHAR(255) NOT NULL`, `valor NUMERIC(15,2) NOT NULL CHECK (valor > 0)`, `data DATE NOT NULL`, `tipo VARCHAR(10) NOT NULL CHECK (tipo IN ('RECEITA','DESPESA'))`, `categoria_id BIGINT NOT NULL REFERENCES categoria(id) ON DELETE RESTRICT`, plus index `idx_movimentacao_categoria_id (categoria_id)` (FR-022)
- [X] T009 [P] Create enum `TipoMovimentacao { RECEITA, DESPESA }` in `backend/src/main/java/br/com/controlefinanceiro/model/TipoMovimentacao.java`
- [X] T010 [P] Write unit test `backend/src/test/java/br/com/controlefinanceiro/util/NomeNormalizadorTest.java` covering: `"  Saúde "` → `"saude"`; `"SAÚDE"`, `"saúde"`, `"Saude"` all → `"saude"`; `"Alimentação"` → `"alimentacao"`; `null` → `null`
- [X] T011 Implement `NomeNormalizador` in `backend/src/main/java/br/com/controlefinanceiro/util/NomeNormalizador.java` with static `normalizar(String)`: `trim` → `Normalizer.normalize(s, Normalizer.Form.NFD)` → remove `\p{M}` → `toLowerCase(Locale.ROOT)` (research R3); make T010 pass
- [X] T012 Create JPA entity `Categoria` in `backend/src/main/java/br/com/controlefinanceiro/model/Categoria.java` mapped to `categoria`: `id` (Long, `@GeneratedValue(strategy = IDENTITY)`), `nome` (`length = 100`, not null), `nomeNormalizado` (column `nome_normalizado`, `length = 100`, not null, no public setter), `tipo` (`@Enumerated(STRING)`, `length = 10`, not null, `updatable = false`), `descricao` (`length = 255`, nullable); protected no-arg constructor; constructor `Categoria(String nome, TipoMovimentacao tipo, String descricao)`; method `alterar(String nome, String descricao)`; private helper that sets `nome = nome.trim()`, `nomeNormalizado = NomeNormalizador.normalizar(nome)`, and `descricao` = trimmed value or `null` when blank (FR-004); method `boolean aceita(TipoMovimentacao tipoMovimentacao)` returning `this.tipo == tipoMovimentacao` (FR-017, RN05/RN06)
- [X] T012a [P] Unit test `backend/src/test/java/br/com/controlefinanceiro/model/CategoriaTest.java`: `aceita(RECEITA)` is true only for a RECEITA category and `aceita(DESPESA)` only for a DESPESA one; constructor trims nome/descricao, blank descricao → `null`, `nomeNormalizado` of `"  Saúde "` is `"saude"`; `alterar` applies the same normalization
- [X] T013 Create JPA entity `Movimentacao` in `backend/src/main/java/br/com/controlefinanceiro/model/Movimentacao.java` mapped to `movimentacao`: `id`, `descricao` (not null, `length = 255`), `valor` (`BigDecimal`, `precision = 15, scale = 2`, not null), `data` (`LocalDate`, not null), `tipo` (`@Enumerated(STRING)`), `categoria` (`@ManyToOne(fetch = LAZY, optional = false)`, `@JoinColumn(name = "categoria_id")`); public constructor with all fields except `id` (no endpoints/services for it in this feature — FR-022; depends on T012)
- [X] T014 Create `CategoriaRepository extends JpaRepository<Categoria, Long>` in `backend/src/main/java/br/com/controlefinanceiro/repository/CategoriaRepository.java` with `boolean existsByNomeNormalizadoAndTipo(String nomeNormalizado, TipoMovimentacao tipo)`, `boolean existsByNomeNormalizadoAndTipoAndIdNot(String nomeNormalizado, TipoMovimentacao tipo, Long id)`, `List<Categoria> findAllByOrderByNomeNormalizadoAscNomeAscIdAsc()`, `List<Categoria> findByTipoOrderByNomeNormalizadoAscNomeAscIdAsc(TipoMovimentacao tipo)` (research R11)
- [X] T015 Create `MovimentacaoRepository extends JpaRepository<Movimentacao, Long>` with `boolean existsByCategoriaId(Long categoriaId)` in `backend/src/main/java/br/com/controlefinanceiro/repository/MovimentacaoRepository.java` (depends on T013)

### Erros padronizados, DTO de resposta e configuração

- [X] T016 [P] Create exception hierarchy in `backend/src/main/java/br/com/controlefinanceiro/exception/`: abstract `RegraNegocioException extends RuntimeException` (fields `HttpStatus status`, `String codigo`, `String titulo`), and subclasses `CategoriaNaoEncontradaException` (404, `CATEGORIA_NAO_ENCONTRADA`, título "Categoria não encontrada", detail `Categoria com identificador {id} não encontrada.`), `CategoriaDuplicadaException` (409, `CATEGORIA_DUPLICADA`, título "Categoria duplicada", detail `Já existe uma categoria do tipo {TIPO} com o nome "{nome}".`), `TipoImutavelException` (400, `TIPO_IMUTAVEL`, detail `O tipo da categoria não pode ser alterado após a criação.`), `CategoriaEmUsoException` (409, `CATEGORIA_EM_USO`, detail `A categoria "{nome}" possui movimentações associadas e não pode ser excluída.`)
- [X] T017 Implement `GlobalExceptionHandler` (`@RestControllerAdvice`) in `backend/src/main/java/br/com/controlefinanceiro/exception/GlobalExceptionHandler.java` returning `ProblemDetail` (`application/problem+json`) with properties `codigo` and, for validation, `erros` = list of `{campo, mensagem}`: `RegraNegocioException` → its status/codigo; `MethodArgumentNotValidException` → 400 `VALIDACAO` (título "Dados inválidos"); `MethodArgumentTypeMismatchException` (query param) and `HttpMessageNotReadableException` whose cause chain contains a Jackson 3 `tools.jackson.databind.exc.InvalidFormatException` with `getTargetType() == TipoMovimentacao.class` (request body) → 400 `TIPO_INVALIDO` (detail `Tipo inválido. Valores aceitos: RECEITA, DESPESA.`), other unreadable bodies → 400 `REQUISICAO_INVALIDA`; `DataIntegrityViolationException` on `uk_categoria_nome_normalizado_tipo` → 409 `CATEGORIA_DUPLICADA` and on the `movimentacao` FK → 409 `CATEGORIA_EM_USO` (race-condition fallback); any other `Exception` → 500 `ERRO_INTERNO` with generic message (contract `Problema` in contracts/categorias-api.yaml)
- [X] T018 Create record `CategoriaResponse(Long id, String nome, TipoMovimentacao tipo, String descricao)` with static `de(Categoria)` in `backend/src/main/java/br/com/controlefinanceiro/dto/CategoriaResponse.java` (depends on T012)
- [X] T019 [P] Create `CorsConfig` (`WebMvcConfigurer`) in `backend/src/main/java/br/com/controlefinanceiro/config/CorsConfig.java` allowing `/api/**` from `app.cors.allowed-origins` for methods GET, POST, PUT, DELETE (research R10)
- [X] T020 Create skeleton `CategoriaService` (`@Service`, `@Transactional(readOnly = true)` at class level, constructor-injected `CategoriaRepository` and `MovimentacaoRepository`) with private `Categoria buscarEntidade(Long id)` throwing `CategoriaNaoEncontradaException`, in `backend/src/main/java/br/com/controlefinanceiro/service/CategoriaService.java`; and skeleton `CategoriaController` (`@RestController`, `@RequestMapping("/api/categorias")`, injects `CategoriaService`, no business rules) in `backend/src/main/java/br/com/controlefinanceiro/controller/CategoriaController.java`

### Infraestrutura de testes de integração

- [X] T021 Create `TestcontainersConfig` (`@TestConfiguration(proxyBeanMethods = false)`) exposing a `@Bean @ServiceConnection PostgreSQLContainer` (`postgres:17`) in `backend/src/test/java/br/com/controlefinanceiro/TestcontainersConfig.java`, and abstract base class `IntegrationTestBase` (`@SpringBootTest`, `@AutoConfigureMockMvc`, `@Import(TestcontainersConfig.class)`, `@BeforeEach` that deletes all `movimentacao` then `categoria` rows) in `backend/src/test/java/br/com/controlefinanceiro/IntegrationTestBase.java`; verify with `cd backend && ./mvnw verify` that the context starts and Flyway applies V1/V2

### Base do frontend

- [X] T022 [P] Create types in `frontend/src/types/categoria.ts` (`TipoMovimentacao = 'RECEITA' | 'DESPESA'` — same name as the backend enum; `Categoria {id, nome, tipo: TipoMovimentacao, descricao: string | null}`; `CategoriaCriacao {nome, tipo, descricao}`; `CategoriaAlteracao {nome, descricao}` — without `tipo`) and `frontend/src/types/problema.ts` (`Problema {status, title, detail, codigo, erros?: {campo, mensagem}[]}`)
- [X] T023 [P] Create Axios instance in `frontend/src/api/http.ts` (`baseURL: import.meta.env.VITE_API_URL`) plus helper `extrairProblema(erro: unknown): Problema` that returns the API Problem Details or a generic "Não foi possível conectar ao servidor." problem
- [X] T024 [P] Create shared components `frontend/src/components/Mensagem.tsx` (success/error banner with `role="alert"`/`role="status"`) and `frontend/src/components/Layout.tsx` (header "Meu Controle Financeiro" + `<Outlet />`)
- [X] T025 [P] Create global responsive stylesheet `frontend/src/index.css` (mobile-first, no horizontal scroll at 360 px — SC-007; visual distinction for RECEITA vs DESPESA badges; table on ≥ 768 px, card list below)
- [X] T026 Create `frontend/src/App.tsx` with `BrowserRouter` routes: `Layout` wrapping `/` → `<Navigate to="/categorias" />`, a placeholder `/categorias` element (replaced in US2), and `*` → `frontend/src/pages/NaoEncontradaPage.tsx` (create it: "Página não encontrada" + link to `/categorias`); render `App` from `frontend/src/main.tsx` importing `index.css`

**Checkpoint**: Foundation ready — `./mvnw verify` e `npm run build` passam; user story implementation can now begin

---

## Phase 3: User Story 1 - Cadastrar categorias de receita e de despesa (Priority: P1) 🎯 MVP

**Goal**: o usuário cadastra categorias informando nome, tipo e descrição opcional, com validação e
bloqueio de duplicidade (RF01, RN01–RN04, FR-001–FR-007).

**Independent Test**: `POST /api/categorias` com uma RECEITA e uma DESPESA retorna `201`; nome
ausente/vazio/só espaços → `400 VALIDACAO`; tipo ausente/inválido → `400`; `" alimentacao "`
DESPESA após "Alimentação" DESPESA → `409 CATEGORIA_DUPLICADA`; mesmo nome com outro tipo → `201`.
Pela UI: `/categorias/nova` cadastra e exibe mensagens de validação.

### Tests for User Story 1 ⚠️

> **NOTE: Write these tests FIRST, ensure they FAIL before implementation**

- [X] T027 [P] [US1] Unit tests (JUnit 5 + Mockito, mocks of `CategoriaRepository`/`MovimentacaoRepository`) in `backend/src/test/java/br/com/controlefinanceiro/service/CategoriaServiceCriacaoTest.java`: creates RECEITA and DESPESA; trims nome/descricao and turns blank descricao into `null`; throws `CategoriaDuplicadaException` when `existsByNomeNormalizadoAndTipo("alimentacao", DESPESA)` is true; does not check other types (same name with RECEITA is allowed)
- [X] T028 [P] [US1] Integration tests (extend `IntegrationTestBase`, MockMvc) in `backend/src/test/java/br/com/controlefinanceiro/controller/CategoriaCriacaoIT.java`: critério 1 (RECEITA `201` + header `Location` `/api/categorias/{id}` + body), critério 2 (DESPESA with descricao `201`), critério 3 (nome missing, `""`, `"   "` → `400`, `codigo=VALIDACAO`, `erros[0].campo=nome`, mensagem "O nome da categoria é obrigatório."), nome with 101 chars → `400` "O nome deve ter no máximo 100 caracteres.", descricao with 256 chars → `400` "A descrição deve ter no máximo 255 caracteres.", tipo missing → `400` "O tipo da categoria é obrigatório.", tipo `"XYZ"` → `400 TIPO_INVALIDO`, critério 4 (`" alimentacao "` DESPESA after "Alimentação" DESPESA → `409 CATEGORIA_DUPLICADA`), "Saude" vs "Saúde" same type → `409`, same name different type → `201`
- [X] T029 [P] [US1] Frontend test in `frontend/src/__tests__/CategoriaForm.test.tsx`: submitting with empty/blank nome shows "O nome da categoria é obrigatório." and does not call `onSubmit`; missing tipo shows "O tipo da categoria é obrigatório."; `erros[]` from a Problem Details is shown next to the matching field; a `409` `detail` is shown at the top of the form (component-level test only; the page is tested in T035)

### Implementation for User Story 1

- [X] T030 [P] [US1] Create record `CategoriaCriacaoRequest` in `backend/src/main/java/br/com/controlefinanceiro/dto/CategoriaCriacaoRequest.java`: `nome` with `@NotBlank(message = "O nome da categoria é obrigatório.")` and `@Size(max = 100, message = "O nome deve ter no máximo 100 caracteres.")`; `tipo` (`TipoMovimentacao`) with `@NotNull(message = "O tipo da categoria é obrigatório.")`; `descricao` optional with `@Size(max = 255, message = "A descrição deve ter no máximo 255 caracteres.")`
- [X] T031 [US1] Implement `@Transactional CategoriaResponse criar(CategoriaCriacaoRequest)` in `backend/src/main/java/br/com/controlefinanceiro/service/CategoriaService.java`: build `Categoria` (normalizes), throw `CategoriaDuplicadaException` if `existsByNomeNormalizadoAndTipo(nomeNormalizado, tipo)`, save, return `CategoriaResponse` (RN03 — compare ignoring accents, case and surrounding spaces); make T027 pass
- [X] T032 [US1] Implement `POST /api/categorias` in `backend/src/main/java/br/com/controlefinanceiro/controller/CategoriaController.java` (`@Valid @RequestBody`, returns `ResponseEntity.created(URI "/api/categorias/{id}")` with body); make T028 pass
- [X] T033 [P] [US1] Create `frontend/src/api/categoriaApi.ts` with `criar(dados: CategoriaCriacao): Promise<Categoria>` (`POST /api/categorias`)
- [X] T034 [US1] Create `frontend/src/components/CategoriaForm.tsx`: fields nome (required, `maxLength` 100), tipo (radio/select RECEITA/DESPESA, required; rendered read-only when prop `tipoSomenteLeitura` is true — used by US3), descricao (optional, `maxLength` 255); client-side validation with the same messages as the backend; props `valoresIniciais`, `onSubmit`, `problema?: Problema` to display field `erros[]` and top-level `detail`; make T029 pass
- [X] T035 [US1] Create `frontend/src/pages/CategoriaFormPage.tsx` (create mode): renders `CategoriaForm`, calls `categoriaApi.criar`; on success shows "Categoria cadastrada com sucesso." with the returned nome, tipo and descrição, plus actions "Cadastrar outra" (clears the form) and "Ver categorias" (link to `/categorias`); on error passes `extrairProblema(erro)` to the form; register route `/categorias/nova` in `frontend/src/App.tsx`; cover with a test in `frontend/src/__tests__/CategoriaFormPage.test.tsx` (mock `categoriaApi`): after a successful submit the page shows the created category's nome, tipo and descrição, and a `409` shows the backend `detail`

**Checkpoint**: US1 funcional e testável isoladamente (API + tela de cadastro)

---

## Phase 4: User Story 2 - Consultar e filtrar categorias (Priority: P1)

**Goal**: listar todas as categorias em ordem alfabética, filtrar por tipo e consultar por
identificador (RF02, RF03, RF06, FR-008–FR-010, FR-015).

**Independent Test**: com 3 RECEITA e 4 DESPESA, `GET /api/categorias` → 7 itens ordenados;
`?tipo=RECEITA` → 3; `?tipo=DESPESA` → 4; `?tipo=XYZ` → `400 TIPO_INVALIDO`;
`GET /api/categorias/{id}` → `200`; id inexistente → `404`. Pela UI: `/categorias` lista, filtra
e reflete o filtro na URL.

### Tests for User Story 2 ⚠️

- [X] T036 [P] [US2] Unit tests in `backend/src/test/java/br/com/controlefinanceiro/service/CategoriaServiceConsultaTest.java`: `listar(null)` uses `findAllByOrderByNomeNormalizadoAscNomeAscIdAsc`; `listar(RECEITA)` uses `findByTipoOrderBy...`; `buscarPorId` returns the response; unknown id throws `CategoriaNaoEncontradaException`
- [X] T037 [P] [US2] Integration tests in `backend/src/test/java/br/com/controlefinanceiro/controller/CategoriaConsultaIT.java` (seed data via `CategoriaRepository`): critério 5 (list all, alphabetical ignoring accents — e.g. "Água" before "Banco"), empty list → `200 []`, critério 8 (filter RECEITA / DESPESA), `?tipo=XYZ` → `400 TIPO_INVALIDO`, critério 6 (`GET /{id}` → `200` with nome, tipo, descricao), unknown id → `404 CATEGORIA_NAO_ENCONTRADA` with detail "Categoria com identificador {id} não encontrada."
- [X] T038 [P] [US2] Frontend test in `frontend/src/__tests__/CategoriasPage.test.tsx` (mock `categoriaApi`): renders the list returned by the API; shows "Nenhuma categoria cadastrada." when empty; selecting "Receitas" calls `listar('RECEITA')` and updates the URL to `?tipo=RECEITA`; shows an error message when the request fails

### Implementation for User Story 2

- [X] T039 [US2] Implement `List<CategoriaResponse> listar(TipoMovimentacao tipo)` (null = all) and `CategoriaResponse buscarPorId(Long id)` in `backend/src/main/java/br/com/controlefinanceiro/service/CategoriaService.java`; make T036 pass
- [X] T040 [US2] Implement `GET /api/categorias` (`@RequestParam(required = false) TipoMovimentacao tipo`) and `GET /api/categorias/{id}` in `backend/src/main/java/br/com/controlefinanceiro/controller/CategoriaController.java`; make T037 pass
- [X] T041 [US2] Add `listar(tipo?: TipoMovimentacao): Promise<Categoria[]>` and `buscarPorId(id: number): Promise<Categoria>` to `frontend/src/api/categoriaApi.ts`
- [X] T042 [P] [US2] Create `frontend/src/components/FiltroTipo.tsx` (options "Todas", "Receitas", "Despesas"; controlled `value`/`onChange`)
- [X] T043 [P] [US2] Create `frontend/src/components/CategoriaLista.tsx`: shows nome, tipo badge (RECEITA/DESPESA visually distinct) and descricao; table on wide screens, cards on narrow screens; per-item "Editar" link to `/categorias/:id/editar` and optional `onExcluir` callback (button rendered only when provided — used by US4)
- [X] T044 [US2] Create `frontend/src/pages/CategoriasPage.tsx`: reads/writes filter from `?tipo=` (`useSearchParams`), loads via `categoriaApi.listar`, shows loading state, empty message "Nenhuma categoria cadastrada.", error via `Mensagem`, success message from navigation state, and a "Nova categoria" link to `/categorias/nova`; replace the `/categorias` placeholder route in `frontend/src/App.tsx`; make T038 pass

**Checkpoint**: US1 + US2 funcionam de forma independente (cadastrar e consultar)

---

## Phase 5: User Story 3 - Alterar nome e descrição de uma categoria (Priority: P2)

**Goal**: alterar nome e descrição mantendo id e tipo; recusar mudança de tipo, duplicidade e nome
inválido (RF04, FR-011, FR-012).

**Independent Test**: `PUT /api/categorias/{id}` com novo nome/descrição → `200`; `tipo`
diferente → `400 TIPO_IMUTAVEL`; nome igual a outra categoria do mesmo tipo → `409`; renomear
mantendo o próprio nome (ou só capitalização) → `200`; id inexistente → `404`. Pela UI:
`/categorias/:id/editar` mostra tipo somente leitura e salva.

### Tests for User Story 3 ⚠️

- [X] T045 [P] [US3] Unit tests in `backend/src/test/java/br/com/controlefinanceiro/service/CategoriaServiceAlteracaoTest.java`: updates nome/descricao keeping tipo; `tipo` informed and different → `TipoImutavelException`; `tipo` equal or `null` → accepted; duplicate check uses `existsByNomeNormalizadoAndTipoAndIdNot` (renaming to own name with different case is accepted); unknown id → `CategoriaNaoEncontradaException`
- [X] T046 [P] [US3] Integration tests in `backend/src/test/java/br/com/controlefinanceiro/controller/CategoriaAlteracaoIT.java`: critério 7 ("Mercado" → "Supermercado" + descricao "Compras do mês", same id and tipo, `200`); `tipo` different → `400 TIPO_IMUTAVEL` and data unchanged; rename "Viagem" to "Lazer" (both DESPESA) → `409 CATEGORIA_DUPLICADA`; rename to `"LAZER"` on the "Lazer" category itself → `200`; blank nome → `400 VALIDACAO`; unknown id → `404`
- [X] T047 [P] [US3] Extend frontend test `frontend/src/__tests__/CategoriaFormPage.test.tsx` (created in T035) with edit-mode cases (mock `categoriaApi`): loads the category, shows tipo as read-only, submits nome/descricao via `alterar`, and shows "Categoria não encontrada" with link to `/categorias` on `404`

### Implementation for User Story 3

- [X] T048 [P] [US3] Create record `CategoriaAlteracaoRequest` in `backend/src/main/java/br/com/controlefinanceiro/dto/CategoriaAlteracaoRequest.java`: `nome` with `@NotBlank(message = "O nome da categoria é obrigatório.")` and `@Size(max = 100, message = "O nome deve ter no máximo 100 caracteres.")`; `descricao` with `@Size(max = 255, message = "A descrição deve ter no máximo 255 caracteres.")`; optional `tipo` (`TipoMovimentacao`, no validation)
- [X] T049 [US3] Implement `@Transactional CategoriaResponse alterar(Long id, CategoriaAlteracaoRequest)` in `backend/src/main/java/br/com/controlefinanceiro/service/CategoriaService.java`: find or 404; if `tipo != null && tipo != categoria.getTipo()` throw `TipoImutavelException`; check `existsByNomeNormalizadoAndTipoAndIdNot(normalizar(nome), tipo, id)` → `CategoriaDuplicadaException`; call `categoria.alterar(nome, descricao)`; make T045 pass
- [X] T050 [US3] Implement `PUT /api/categorias/{id}` (`@Valid @RequestBody`, returns `200` with body) in `backend/src/main/java/br/com/controlefinanceiro/controller/CategoriaController.java`; make T046 pass
- [X] T051 [US3] Add `alterar(id: number, dados: CategoriaAlteracao): Promise<Categoria>` to `frontend/src/api/categoriaApi.ts`
- [X] T052 [US3] Extend `frontend/src/pages/CategoriaFormPage.tsx` with edit mode (route param `id`): load via `buscarPorId`, render `CategoriaForm` with `tipoSomenteLeitura`, save via `alterar` sending only `nome` and `descricao` (never `tipo`), navigate to `/categorias` with "Categoria atualizada com sucesso."; on `404` show "Categoria não encontrada" + link; register route `/categorias/:id/editar` in `frontend/src/App.tsx`; make T047 pass

**Checkpoint**: US1–US3 funcionam de forma independente

---

## Phase 6: User Story 4 - Excluir categorias não utilizadas (Priority: P2)

**Goal**: excluir definitivamente categorias sem movimentações, com confirmação, e recusar a
exclusão de categorias em uso (RF05, RN07, FR-013, FR-014, FR-022).

**Independent Test**: `DELETE /api/categorias/{id}` sem movimentações → `204` e `GET` seguinte →
`404`; com uma movimentação inserida via `MovimentacaoRepository` → `409 CATEGORIA_EM_USO` e a
categoria continua existindo; id inexistente → `404`. Pela UI: confirmar exclui, cancelar mantém,
categoria em uso exibe a mensagem do backend.

### Tests for User Story 4 ⚠️

- [X] T053 [P] [US4] Unit tests in `backend/src/test/java/br/com/controlefinanceiro/service/CategoriaServiceExclusaoTest.java`: deletes when `existsByCategoriaId` is false; throws `CategoriaEmUsoException` (and never calls `delete`) when true; unknown id → `CategoriaNaoEncontradaException`
- [X] T054 [P] [US4] Integration tests in `backend/src/test/java/br/com/controlefinanceiro/controller/CategoriaExclusaoIT.java`: critério 9 (`204`, then `GET` → `404`); critério 10 (save a `Movimentacao` with `valor` 50.00, `data` today, tipo DESPESA linked to the category via `MovimentacaoRepository`, then `DELETE` → `409 CATEGORIA_EM_USO` with the detail message, and the category still exists); unknown id → `404`; also assert that deleting the `categoria` row directly via repository while referenced fails (FK `ON DELETE RESTRICT`)
- [X] T055 [P] [US4] Frontend test in `frontend/src/__tests__/ExclusaoCategoria.test.tsx` (mock `categoriaApi`): clicking "Excluir" opens confirmation; "Cancelar" does not call `excluir`; "Confirmar" calls `excluir` and removes the item with "Categoria excluída com sucesso."; a `409` shows the backend `detail`

### Implementation for User Story 4

- [X] T056 [US4] Implement `@Transactional void excluir(Long id)` in `backend/src/main/java/br/com/controlefinanceiro/service/CategoriaService.java`: find or 404; if `movimentacaoRepository.existsByCategoriaId(id)` throw `CategoriaEmUsoException`; else delete; make T053 pass
- [X] T057 [US4] Implement `DELETE /api/categorias/{id}` returning `204 No Content` in `backend/src/main/java/br/com/controlefinanceiro/controller/CategoriaController.java`; make T054 pass
- [X] T058 [US4] Add `excluir(id: number): Promise<void>` to `frontend/src/api/categoriaApi.ts`
- [X] T059 [P] [US4] Create accessible `frontend/src/components/ConfirmacaoDialog.tsx` (`role="dialog"`, title, message `Deseja excluir a categoria "{nome}"?`, buttons "Cancelar" and "Confirmar")
- [X] T060 [US4] Wire deletion in `frontend/src/pages/CategoriasPage.tsx`: pass `onExcluir` to `CategoriaLista`, open `ConfirmacaoDialog`, call `categoriaApi.excluir`, remove item and show "Categoria excluída com sucesso.", or show the Problem Details `detail` on `409`/`404`; make T055 pass

**Checkpoint**: todas as histórias funcionam de forma independente

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Improvements that affect multiple user stories

- [X] T061 [P] Create `README.md` at the repository root describing the project, prerequisites (JDK 21+, Node 20+, Docker), how to run database/backend/frontend/tests, and linking to `specs/001-gerenciamento-categorias/quickstart.md`
- [X] T062 [P] Add a concurrency integration test in `backend/src/test/java/br/com/controlefinanceiro/controller/CategoriaConcorrenciaIT.java`: two parallel `POST`s of the same nome/tipo result in exactly one `201` and one `409 CATEGORIA_DUPLICADA` (edge case; exercises the `DataIntegrityViolationException` fallback from T017)
- [X] T062a [P] Add performance integration test in `backend/src/test/java/br/com/controlefinanceiro/controller/CategoriaDesempenhoIT.java`: seed 500 categories (250 RECEITA, 250 DESPESA) via `CategoriaRepository.saveAll`, then assert `GET /api/categorias` and `GET /api/categorias?tipo=DESPESA` each complete in under 1 second (SC-005), measured after one warm-up request
- [X] T063 Review backend code against the Constitution: no business rule in controllers/repositories, no duplicated validation messages (extract constants if repeated), all endpoints covered by IT tests for success and error
- [X] T064 Verify responsiveness manually at 360 px, 768 px and 1280 px widths in `frontend/src/index.css` (SC-007) and fix any horizontal scroll
- [X] T065 Run `cd backend && ./mvnw verify` and `cd frontend && npm test -- --run && npm run build`; all must pass
- [X] T066 Execute the manual validation in `specs/001-gerenciamento-categorias/quickstart.md` (API steps 1–14 and UI steps 1–6) and record any deviation

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: no dependencies — start immediately
- **Foundational (Phase 2)**: depends on Setup — BLOCKS all user stories
- **User Stories (Phases 3–6)**: depend on Foundational
- **Polish (Phase 7)**: depends on all user stories

### User Story Dependencies

- **US1 (P1)**: only Foundational. MVP.
- **US2 (P1)**: only Foundational (tests seed data via repository). Its `/categorias` page is the
  "Ver categorias" link target of US1 and the redirect target of US3; until US2 is done, the
  placeholder from T026 is shown.
- **US3 (P2)**: Foundational + `CategoriaForm` (T034) and `CategoriaFormPage` (T035) from US1.
- **US4 (P2)**: Foundational for the API; its UI (T060) extends `CategoriasPage` from US2 (T044).

### Shared files (sequential edits, never [P] across stories)

`CategoriaService.java` (T020 → T031 → T039 → T049 → T056), `CategoriaController.java`
(T020 → T032 → T040 → T050 → T057), `categoriaApi.ts` (T033 → T041 → T051 → T058),
`App.tsx` (T026 → T035 → T044 → T052), `CategoriaFormPage.tsx` (T035 → T052),
`CategoriaFormPage.test.tsx` (T035 → T047),
`CategoriasPage.tsx` (T044 → T060).

### Within Each User Story

- Tests first (must FAIL) → DTOs → service → controller → frontend API → components → page
- Story complete (checkpoint) before moving to the next priority

### Parallel Opportunities

- Setup: T004, T005, T006 in parallel after T002/T003 (T005 is independent of the backend entirely)
- Foundational: T009, T010, T012a, T016, T019 in parallel; then T011 (after T010) and
  T012 → T013 → T015, T012 → T014, T012 → T018; frontend T022–T025 in parallel with all backend
  foundational tasks
- In each story, the three test tasks are [P]; backend and frontend tracks can proceed in parallel
- After Foundational, the backend parts of US1–US4 can be developed by different people, as long
  as the shared-file order above is respected

---

## Parallel Example: User Story 1

```bash
# Tests first, together:
Task: "Unit tests in backend/src/test/java/br/com/controlefinanceiro/service/CategoriaServiceCriacaoTest.java"
Task: "Integration tests in backend/src/test/java/br/com/controlefinanceiro/controller/CategoriaCriacaoIT.java"
Task: "Frontend test in frontend/src/__tests__/CategoriaForm.test.tsx"

# Then, in parallel tracks:
Task: "Create CategoriaCriacaoRequest in backend/src/main/java/br/com/controlefinanceiro/dto/CategoriaCriacaoRequest.java"
Task: "Create frontend/src/api/categoriaApi.ts with criar()"
```

## Parallel Example: User Story 2

```bash
Task: "Unit tests in backend/.../service/CategoriaServiceConsultaTest.java"
Task: "Integration tests in backend/.../controller/CategoriaConsultaIT.java"
Task: "Frontend test in frontend/src/__tests__/CategoriasPage.test.tsx"
Task: "Create frontend/src/components/FiltroTipo.tsx"
Task: "Create frontend/src/components/CategoriaLista.tsx"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (CRITICAL - blocks all stories)
3. Complete Phase 3: User Story 1
4. **STOP and VALIDATE**: run `CategoriaCriacaoIT` and quickstart API steps 1–5
5. Demo

### Incremental Delivery

1. Setup + Foundational → foundation ready
2. US1 (cadastrar) → validate → demo (MVP)
3. US2 (consultar/filtrar) → validate → demo — first version usable end-to-end in the UI
4. US3 (alterar) → validate → demo
5. US4 (excluir) → validate → demo — first version complete (Constitution, Princípio VII)
6. Polish → full quickstart validation

---

## Notes

- [P] tasks = different files, no dependencies
- [Story] label maps task to specific user story for traceability
- Each user story should be independently completable and testable
- Verify tests fail before implementing
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
- Tests are split per story (`CategoriaCriacaoIT`, `CategoriaConsultaIT`, ...) so each story is
  independently testable and test tasks can run in parallel (reflected in plan.md)
- Task IDs with suffix `a` (T012a, T062a) were added after `/speckit-analyze` to avoid renumbering

---

## Phase 8: Convergence

- [X] T067 Replace the `codigo` `CONFLITO` returned for unmapped `DataIntegrityViolationException` in `backend/src/main/java/br/com/controlefinanceiro/exception/GlobalExceptionHandler.java` with a value listed in the `Problema.codigo` enum of `contracts/categorias-api.yaml` (respond `500 ERRO_INTERNO` with the generic message, since an unmapped integrity violation is unexpected), and cover it with a unit test of the handler per plan: R4 error format / contracts/categorias-api.yaml (contradicts)
- [X] T068 Apply the length limits to the trimmed values (nome ≤ 100, descrição ≤ 255) instead of the raw input in `backend/src/main/java/br/com/controlefinanceiro/dto/CategoriaCriacaoRequest.java` and `CategoriaAlteracaoRequest.java` (e.g. a custom constraint that trims before measuring, keeping messages "O nome deve ter no máximo 100 caracteres." / "A descrição deve ter no máximo 255 caracteres."), adding integration tests where `"  " + 100 chars + "  "` is accepted and 101 trimmed chars is rejected per FR-004/FR-007 (partial)
- [X] T069 Remove the session-generated `frontend/.env` (it points `VITE_API_URL` to `http://localhost:8081`), so the frontend uses the documented default `http://localhost:8080` from `frontend/.env.example`/`README.md` per T006 / quickstart.md (unrequested)
- [X] T070 Execute manually in a browser the UI steps 2, 4 and 5 of `specs/001-gerenciamento-categorias/quickstart.md` (cadastro com validação, edição com tipo somente leitura, exclusão com confirmação e categoria em uso) and record any deviation; they were so far verified only by automated component tests per T066 (partial) — validado manualmente pelo usuário em 2026-12-01: passos 2, 4 e 5 funcionaram sem desvios
