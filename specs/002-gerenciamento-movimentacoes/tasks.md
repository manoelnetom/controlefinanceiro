---

description: "Task list for feature 002-gerenciamento-movimentacoes"
---

# Tasks: Gerenciamento de Movimentações Financeiras

**Input**: Design documents from `/specs/002-gerenciamento-movimentacoes/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/movimentacoes-api.yaml,
contracts/ui-rotas.md, quickstart.md

**Tests**: INCLUÍDOS. Exigidos pela Constituição (Princípio IV: unitários das regras, integração
de todos os endpoints, sucesso e erro) e pela spec (SC-006: os 16 critérios de aceitação
verificados por testes automatizados). Em cada história, escreva os testes primeiro e confirme
que falham antes de implementar.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (US1–US5)
- Include exact file paths in descriptions

## Path Conventions

- `B/` = `backend/src/main/java/br/com/controlefinanceiro/`
- `BT/` = `backend/src/test/java/br/com/controlefinanceiro/`
- `F/` = `frontend/src/`
- Frontend em **JavaScript** (`.js`/`.jsx`) — decisão do usuário (research R1).
- Mensagens ao usuário em pt-BR; erros no formato Problem Details da 001 (`codigo`, `erros[]`).
- Reutilizar sem recriar: `TipoMovimentacao`, `Categoria` (+ `aceita(tipo)`), `CategoriaRepository`,
  `IntegrationTestBase`, `TestcontainersConfig`, `Mensagem`, `ConfirmacaoDialog`, `extrairProblema`.

## Mapeamento das histórias (spec.md)

| Story | Título | Prioridade | Endpoints / Telas |
|---|---|---|---|
| US1 | Registrar receitas e despesas | P1 🎯 MVP | `POST /api/movimentacoes`, `/movimentacoes/nova` |
| US2 | Consultar e filtrar o histórico | P1 | `GET /api/movimentacoes[?…]`, `GET /api/movimentacoes/{id}`, `/movimentacoes` |
| US3 | Resumo financeiro do período | P1 | `GET /api/movimentacoes/resumo`, cartões de resumo em `/movimentacoes` |
| US4 | Alterar movimentação | P2 | `PUT /api/movimentacoes/{id}`, `/movimentacoes/:id/editar` |
| US5 | Excluir movimentação | P2 | `DELETE /api/movimentacoes/{id}`, ação Excluir em `/movimentacoes` |

---

## Phase 1: Setup — Conversão do frontend para JavaScript (research R1)

**Purpose**: deixar todo o frontend em JavaScript **sem mudar comportamento**, antes de criar as
telas de movimentações. Critério de saída: os 21 testes da 001 passam, `npm run build` e
`npx oxlint` limpos.

- [X] T001 Convert frontend tooling to JavaScript: in `frontend/package.json` remove devDependencies `typescript`, `@types/node`, `@types/react`, `@types/react-dom` and set `"build": "vite build"`; rename `frontend/vite.config.ts` → `frontend/vite.config.js` (same content, `setupFiles: './src/setupTests.js'`); delete `frontend/tsconfig.json`, `frontend/tsconfig.app.json`, `frontend/tsconfig.node.json`; in `frontend/index.html` change the script to `/src/main.jsx`; in `frontend/.oxlintrc.json` remove `"typescript"` from `plugins`; run `npm install` to update `frontend/package-lock.json`
- [X] T002 Move constants from `F/types/categoria.ts` to new `F/constants/tipoMovimentacao.js` exporting `TIPOS_MOVIMENTACAO = ['RECEITA', 'DESPESA']` and `ROTULO_TIPO = { RECEITA: 'Receita', DESPESA: 'Despesa' }` (add JSDoc comment describing the `Categoria` shape `{id, nome, tipo, descricao}`); delete `F/types/categoria.ts`, `F/types/problema.ts` and the `F/types/` folder
- [X] T003 [P] Convert `F/api/http.ts` → `F/api/http.js` and `F/api/categoriaApi.ts` → `F/api/categoriaApi.js`, removing type annotations/generics only (keep `extrairProblema` logic and messages identical)
- [X] T004 [P] Convert components to JSX removing types only: `F/components/{CategoriaForm,CategoriaLista,ConfirmacaoDialog,FiltroTipo,Layout,Mensagem}.tsx` → `.jsx`; update imports to `../constants/tipoMovimentacao`
- [X] T005 [P] Convert `F/pages/{CategoriaFormPage,CategoriasPage,NaoEncontradaPage}.tsx` → `.jsx`, `F/App.tsx` → `F/App.jsx`, `F/main.tsx` → `F/main.jsx`, `F/setupTests.ts` → `F/setupTests.js`, removing types only
- [X] T006 [P] Convert tests: `F/__tests__/{CategoriaForm,CategoriaFormPage,CategoriasPage,ExclusaoCategoria}.test.tsx` → `.test.jsx` and `F/__tests__/utilitarios.ts` → `utilitarios.js`, removing types only (assertions unchanged)
- [X] T007 Validate the conversion: `cd frontend && npm test -- --run` (21 tests pass), `npm run build`, `npx oxlint` (no warnings); confirm with `find frontend/src -name '*.ts*'` that no TypeScript file remains; update `README.md` line "frontend/ … React, TypeScript, …" to "React, JavaScript, …"

**Checkpoint**: frontend 100% JavaScript, comportamento da 001 preservado

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core infrastructure that MUST be complete before ANY user story can be implemented

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

### Banco, entidade e repositório

- [X] T008 [P] Create Flyway migration `backend/src/main/resources/db/migration/V3__indices_movimentacao.sql` with `CREATE INDEX idx_movimentacao_data_id ON movimentacao (data DESC, id DESC);` (do NOT edit V1/V2)
- [X] T009 [P] Write unit test `BT/model/MovimentacaoTest.java`: constructor stores `descricao` trimmed (`"  Supermercado "` → `"Supermercado"`) and all fields; `alterar(descricao, valor, data, tipo, categoria)` replaces all five fields and trims `descricao`
- [X] T010 Update `B/model/Movimentacao.java` (keep table mapping and existing constructor signature): constructor applies `descricao.trim()`; add `public void alterar(String descricao, BigDecimal valor, LocalDate data, TipoMovimentacao tipo, Categoria categoria)` replacing all fields (trim on descricao); make T009 pass (depends on T009)
- [X] T011 [P] Create `B/repository/MovimentacaoSpecifications.java` (final class, static methods returning `Specification<Movimentacao>`): `doTipo(TipoMovimentacao)`, `daCategoria(Long categoriaId)` (`root.get("categoria").get("id")`), `aPartirDe(LocalDate)` (`data >= `), `ate(LocalDate)` (`data <= `); each returns `null`-safe "no restriction" when the argument is `null` (research R5)
- [X] T012 Update `B/repository/MovimentacaoRepository.java`: keep `existsByCategoriaId`; extend `JpaSpecificationExecutor<Movimentacao>`; override `findAll(Specification<Movimentacao>, Sort)` with `@EntityGraph(attributePaths = "categoria")`; add `@EntityGraph(attributePaths = "categoria") Optional<Movimentacao> findComCategoriaById(Long id)` (via `@Query("select m from Movimentacao m where m.id = :id")`); add `@Query` aggregate `TotaisPeriodo totaisNoPeriodo(LocalDate inicio, LocalDate fim)` = `select new br.com.controlefinanceiro.dto.TotaisPeriodo(coalesce(sum(case when m.tipo = RECEITA then m.valor end), 0.00BD), coalesce(sum(case when m.tipo = DESPESA then m.valor end), 0.00BD)) from Movimentacao m where m.data between :inicio and :fim` (use the BigDecimal literal `0.00BD` — not the integer `0` — so both constructor arguments are `BigDecimal`) (use the enum literal `br.com.controlefinanceiro.model.TipoMovimentacao.RECEITA`) (depends on T011, T014)

### DTOs, validações e exceções

- [X] T013 [P] Add to `B/dto/MensagensValidacao.java`: `DESCRICAO_OBRIGATORIA = "A descrição é obrigatória."` (reuse the existing `DESCRICAO_TAMANHO` for the 255-character limit — do not duplicate it), `VALOR_OBRIGATORIO = "O valor é obrigatório."`, `VALOR_POSITIVO = "O valor deve ser maior que zero."`, `VALOR_DIGITOS = "O valor deve ter no máximo 13 dígitos inteiros e 2 casas decimais."`, `DATA_OBRIGATORIA = "A data é obrigatória."`, `TIPO_MOVIMENTACAO_OBRIGATORIO = "O tipo da movimentação é obrigatório."`, `CATEGORIA_OBRIGATORIA = "A categoria é obrigatória."`; then create record `B/dto/MovimentacaoRequest.java(String descricao, BigDecimal valor, LocalDate data, TipoMovimentacao tipo, Long categoriaId)` with: descricao `@NotBlank` + `@TamanhoMaximoSemEspacos(max = 255)`; valor `@NotNull` + `@Positive` + `@Digits(integer = 13, fraction = 2)`; data `@NotNull`; tipo `@NotNull`; categoriaId `@NotNull` — each with the constants above
- [X] T014 [P] Create records in `B/dto/`: `MovimentacaoResponse(Long id, String descricao, BigDecimal valor, LocalDate data, TipoMovimentacao tipo, Long categoriaId, String categoriaNome)` with static `de(Movimentacao)`; `FiltroMovimentacoes(TipoMovimentacao tipo, Long categoriaId, LocalDate dataInicio, LocalDate dataFim)`; `TotaisPeriodo(BigDecimal receitas, BigDecimal despesas)`; `ResumoFinanceiroResponse(LocalDate dataInicio, LocalDate dataFim, BigDecimal totalReceitas, BigDecimal totalDespesas, BigDecimal saldo)`
- [X] T015 [P] Create exceptions in `B/exception/` extending `RegraNegocioException`: `MovimentacaoNaoEncontradaException(Long id)` → 404 `MOVIMENTACAO_NAO_ENCONTRADA`, title "Movimentação não encontrada", detail `Movimentação com identificador {id} não encontrada.`; `CategoriaReferenciadaInexistenteException(Long categoriaId)` → 400 `CATEGORIA_NAO_ENCONTRADA`, title "Categoria não encontrada", detail `Categoria com identificador {id} não encontrada.`; `CategoriaIncompativelException(String nomeCategoria, TipoMovimentacao tipoCategoria, TipoMovimentacao tipoMovimentacao)` → 400 `CATEGORIA_INCOMPATIVEL`, title "Categoria incompatível", detail `A categoria "{nome}" é do tipo {TIPO_CATEGORIA} e não pode ser usada em uma movimentação do tipo {TIPO_MOV}.`; `PeriodoInvalidoException()` → 400 `PERIODO_INVALIDO`, title "Período inválido", detail `A data inicial deve ser anterior ou igual à data final.`
- [X] T016 Extend `B/exception/GlobalExceptionHandler.java` (research R8) and cover in `BT/exception/GlobalExceptionHandlerTest.java`: (a) `HttpMessageNotReadableException` caused by Jackson 3 `InvalidFormatException`/`MismatchedInputException` whose target type is `LocalDate` or `BigDecimal` → 400 `VALIDACAO` with `erros=[{campo: <last path field name>, mensagem: "Data inválida." | "Valor inválido."}]` (keep the existing `TipoMovimentacao` → `TIPO_INVALIDO` rule first); (b) `MethodArgumentTypeMismatchException` for `LocalDate` query params → 400 `REQUISICAO_INVALIDA`, detail `O parâmetro '{nome}' deve ser uma data no formato AAAA-MM-DD.`; (c) `DataIntegrityViolationException` on `fk_movimentacao_categoria` whose message contains `is not present` → 400 `CATEGORIA_NAO_ENCONTRADA` (detail "A categoria informada não foi encontrada."), while `is still referenced` keeps 409 `CATEGORIA_EM_USO`; all existing 001 tests must still pass

### Serviço, controller e infraestrutura de testes

- [X] T017 Create skeleton `B/service/MovimentacaoService.java` (`@Service`, `@Transactional(readOnly = true)`, injects `MovimentacaoRepository` and `CategoriaRepository`) with private helpers `Movimentacao buscarEntidade(Long id)` (uses `findComCategoriaById`, throws `MovimentacaoNaoEncontradaException`), `Categoria buscarCategoriaReferenciada(Long categoriaId)` (throws `CategoriaReferenciadaInexistenteException`) and `void validarCompatibilidade(Categoria, TipoMovimentacao)` (throws `CategoriaIncompativelException` when `!categoria.aceita(tipo)`); and skeleton `B/controller/MovimentacaoController.java` (`@RestController`, `@RequestMapping("/api/movimentacoes")`, no business rules)
- [X] T018 [P] Add helper to `BT/IntegrationTestBase.java` (keep existing helpers): `protected Movimentacao salvarMovimentacao(String descricao, String valor, LocalDate data, Categoria categoria)` saving a movimentação with `tipo = categoria.getTipo()` and `new BigDecimal(valor)`

### Base do frontend

- [X] T019 [P] Write `F/__tests__/formatadores.test.js` then implement `F/utils/formatadores.js`: `formatarMoeda(valor)` → `Intl.NumberFormat('pt-BR', {style: 'currency', currency: 'BRL'})` (e.g. `1234.56` → `R$ 1.234,56`, `-120` → `-R$ 120,00`; normalize the non-breaking space so tests compare `R$ 1.234,56`); `formatarData('2026-11-05')` → `05/11/2026` without timezone shift; `mesCorrente(hoje = new Date())` → `{dataInicio: 'AAAA-MM-01', dataFim: 'AAAA-MM-<último dia>'}` (test 2026-02 → `2026-02-28`, 2028-02 → `2028-02-29`, dezembro → `31`); `converterValor('1.234,56')` → `1234.56`, `'10,5'` → `10.5`, `'abc'`/`''` → `null`
- [X] T020 Update `F/components/Layout.jsx` with navigation links "Movimentações" (`/movimentacoes`) and "Categorias" (`/categorias`) using `NavLink` (active item highlighted); update `F/App.jsx`: `/` → `<Navigate to="/movimentacoes" replace />` and placeholder route `movimentacoes` (replaced in US2); add to `F/index.css` styles for nav, `.valor-receita`/`.valor-despesa` (color + sign), `.resumo` cards (grid, stacked below 768 px) and `.filtros` (wrap) — no horizontal scroll at 360 px; existing category tests must still pass

**Checkpoint**: `./mvnw verify` (suíte da 001 + novos testes de base) e `npm test -- --run` verdes

---

## Phase 3: User Story 1 - Registrar receitas e despesas (Priority: P1) 🎯 MVP

**Goal**: registrar movimentações válidas com categoria existente e compatível, inclusive
retroativas (RF01, RN01–RN07, RN11, FR-001–FR-007).

**Independent Test**: `POST /api/movimentacoes` com receita/categoria de receita e
despesa/categoria de despesa → `201`; valor `0`/negativo/`10.555`/acima do máximo → `400
VALIDACAO`; categoria `999999` → `400 CATEGORIA_NAO_ENCONTRADA`; receita com categoria de despesa
→ `400 CATEGORIA_INCOMPATIVEL`; data retroativa e futura → `201`. Pela UI: `/movimentacoes/nova`.

### Tests for User Story 1 ⚠️

> **NOTE: Write these tests FIRST, ensure they FAIL before implementation**

- [X] T021 [P] [US1] Unit tests `BT/service/MovimentacaoServiceRegistroTest.java` (Mockito): registers RECEITA with RECEITA category and DESPESA with DESPESA category (saves, returns response with `categoriaNome`); nonexistent `categoriaId` → `CategoriaReferenciadaInexistenteException` and `save` never called; RECEITA with DESPESA category (and vice-versa) → `CategoriaIncompativelException`, `save` never called; past and future dates accepted
- [X] T022 [P] [US1] Integration tests `BT/controller/MovimentacaoRegistroIT.java` (extends `IntegrationTestBase`): critério 1 (`201`, `Location` `/api/movimentacoes/{id}`, body with `valor` 5000.00, `data` "2026-11-05", `categoriaNome`); critério 2 (DESPESA 350.75); critério 3 (`valor` 0, -10 → `400 VALIDACAO` campo `valor` "O valor deve ser maior que zero."); `valor` 10.555 and 99999999999999.99 → "O valor deve ter no máximo 13 dígitos inteiros e 2 casas decimais."; critério 4 (`categoriaId` 999999 → `400 CATEGORIA_NAO_ENCONTRADA`); critério 5 (RECEITA + DESPESA category and DESPESA + RECEITA category → `400 CATEGORIA_INCOMPATIVEL` with the detail text); RN01 (each required field missing → `VALIDACAO` with the matching `campo` and message); descrição `"   "` → "A descrição é obrigatória."; `"  Feira  "` saved as `"Feira"`; `data` "2026-02-31" → `VALIDACAO` campo `data` "Data inválida."; `tipo` "XYZ" → `TIPO_INVALIDO`; RN11 data "2026-03-15" → `201`; data futura "2027-01-10" → `201`
- [X] T023 [P] [US1] Frontend test `F/__tests__/MovimentacaoForm.test.jsx` (mock `categoriaApi`): choosing "Despesa" loads `listar('DESPESA')` and lists only those categories; switching to "Receita" reloads and clears an incompatible selected category; empty submit shows "A descrição é obrigatória.", "O valor é obrigatório.", "O tipo da movimentação é obrigatório.", "A categoria é obrigatória." and does not call `onSubmit`; valor `0` → "O valor deve ser maior que zero."; valor `1.234,56` submits `valor: 1234.56`; no category of the chosen type shows "Cadastre uma categoria de despesa antes de registrar." with link to `/categorias/nova`; backend `erros[]` shown next to the field and other `detail` at the top

### Implementation for User Story 1

- [X] T024 [US1] Implement `@Transactional MovimentacaoResponse registrar(MovimentacaoRequest)` in `B/service/MovimentacaoService.java`: `buscarCategoriaReferenciada` → `validarCompatibilidade` → `new Movimentacao(...)` → save → `MovimentacaoResponse.de`; make T021 pass
- [X] T025 [US1] Implement `POST /api/movimentacoes` in `B/controller/MovimentacaoController.java` (`@Valid @RequestBody MovimentacaoRequest`, `201 Created` with `Location` built from the current request + `/{id}`); make T022 pass
- [X] T026 [P] [US1] Create `F/api/movimentacaoApi.js` with `criar(dados)` → `POST /api/movimentacoes` returning `data`
- [X] T027 [US1] Create `F/components/MovimentacaoForm.jsx`: fields Tipo (radio Receita/Despesa), Categoria (`<select>` loaded with `categoriaApi.listar(tipo)` whenever tipo changes; cleared if incompatible — FR-022; empty-type warning with link), Descrição (`maxLength` 255), Valor (text, `inputMode="decimal"`, parsed with `converterValor`), Data (`<input type="date">`, default today in create mode); client validation with the backend messages; props `valoresIniciais`, `onSubmit({descricao, valor, data, tipo, categoriaId})`, `problema`, `enviando`; make T023 pass
- [X] T028 [US1] Create `F/pages/MovimentacaoFormPage.jsx` (create mode): renders `MovimentacaoForm`, calls `movimentacaoApi.criar`; on success shows "Movimentação registrada com sucesso." with the created movimentação (data `DD/MM/AAAA`, descrição, categoria, tipo badge and valor in `R$`) and actions "Registrar outra" (clears the form) and "Ver movimentações" (link to `/movimentacoes` + `location.state?.voltarPara` search, when present); on error passes `extrairProblema(erro)`; register route `movimentacoes/nova` in `F/App.jsx`; add create-mode tests in `F/__tests__/MovimentacaoFormPage.test.jsx` (after success the created data is shown; "Registrar outra" empties the form; 400 `CATEGORIA_INCOMPATIVEL` detail shown)

**Checkpoint**: US1 funcional isoladamente (API + formulário)

---

## Phase 4: User Story 2 - Consultar e filtrar o histórico (Priority: P1)

**Goal**: listagem em ordem cronológica decrescente, consulta por id e filtros combináveis
por tipo, categoria e período (RF02, RF03, RF06–RF08, FR-008–FR-011, FR-019, FR-023).

**Independent Test**: com dados em 31/10, 01/11, 05/11, 10/11, 20/11: lista sem filtros na ordem
correta; filtros isolados e combinados; período inclusivo; `dataInicio > dataFim` → `400
PERIODO_INVALIDO`; categoria inexistente no filtro → `400`; id inexistente → `404`. Pela UI:
`/movimentacoes` abre no mês corrente com filtros na URL.

### Tests for User Story 2 ⚠️

- [X] T029 [P] [US2] Unit tests `BT/service/MovimentacaoServiceConsultaTest.java`: `listar` combines only the informed filters and sorts by `data DESC, id DESC`; `dataInicio > dataFim` → `PeriodoInvalidoException`; nonexistent `categoriaId` filter → `CategoriaReferenciadaInexistenteException`; `buscarPorId` unknown → `MovimentacaoNaoEncontradaException`
- [X] T030 [P] [US2] Integration tests `BT/controller/MovimentacaoConsultaIT.java`: critério 6 (all items, order 20/11, 10/11, 05/11, 01/11, 31/10; same date → higher id first; fields `descricao`, `valor`, `data`, `tipo`, `categoriaNome`); critério 7 (`GET /{id}` → `200`; unknown → `404 MOVIMENTACAO_NAO_ENCONTRADA`); critério 10 (`?tipo=DESPESA`); critério 11 (`?categoriaId=`); critério 12 (`?dataInicio=2026-11-01&dataFim=2026-11-30` excludes 31/10 and 01/12, includes both limits); only `dataInicio` / only `dataFim` (open period); combined tipo+categoria+período; `dataInicio` after `dataFim` → `400 PERIODO_INVALIDO`; `categoriaId=999999` → `400 CATEGORIA_NAO_ENCONTRADA`; `tipo=XYZ` → `400 TIPO_INVALIDO`; `dataInicio=31-12-2026` → `400 REQUISICAO_INVALIDA`; empty result → `200 []`; renaming a category (via `PUT /api/categorias/{id}`) changes `categoriaNome` in the list
- [X] T031 [P] [US2] Frontend test `F/__tests__/MovimentacoesPage.test.jsx` (mock APIs, fixed date 2026-12-01): without URL params calls `listar` with `dataInicio=2026-12-01`, `dataFim=2026-12-31`; renders date `05/11/2026`, value `+ R$ 5.000,00` for receita and `- R$ 350,75` for despesa (ASCII hyphen — FR-019) with type badges, category name; changing tipo/categoria/period updates the URL and calls `listar` with the filters; "Todo o período" sets `?periodo=todos` and calls `listar` without dates; "Limpar filtros" returns to current month; empty → "Nenhuma movimentação encontrada."; API error shown in `role="alert"`

### Implementation for User Story 2

- [X] T032 [US2] Implement in `B/service/MovimentacaoService.java`: `List<MovimentacaoResponse> listar(FiltroMovimentacoes)` (validate period → `PeriodoInvalidoException`; if `categoriaId` informed and `!categoriaRepository.existsById` → `CategoriaReferenciadaInexistenteException`; combine `MovimentacaoSpecifications`; `Sort.by(DESC, "data").and(Sort.by(DESC, "id"))`) and `MovimentacaoResponse buscarPorId(Long id)`; make T029 pass
- [X] T033 [US2] Implement `GET /api/movimentacoes` (`@RequestParam(required = false)` `tipo`, `categoriaId`, `dataInicio`, `dataFim` as `LocalDate` ISO) and `GET /api/movimentacoes/{id}` in `B/controller/MovimentacaoController.java`; make T030 pass
- [X] T034 [US2] Add `listar({tipo, categoriaId, dataInicio, dataFim})` (omit empty params) and `buscarPorId(id)` to `F/api/movimentacaoApi.js`
- [X] T035 [P] [US2] Create `F/components/FiltrosMovimentacao.jsx`: date inputs "De"/"Até", tipo (Todos/Receitas/Despesas), categoria `<select>` (all categories, or only those of the selected tipo), buttons "Todo o período" and "Limpar filtros"; controlled via props `filtros`, `categorias`, `onChange`
- [X] T036 [P] [US2] Create `F/components/MovimentacaoLista.jsx`: `<ul aria-label="Movimentações">` items with `formatarData`, descrição, categoria, badge (`ROTULO_TIPO`), value with sign and class `valor-receita`/`valor-despesa` (`+ R$ …` / `- R$ …`, ASCII hyphen — FR-019), "Editar" link to `/movimentacoes/:id/editar` (passing current search as `state.voltarPara`) and optional `onExcluir` button (used by US5); table layout ≥ 768 px, cards below
- [X] T037 [US2] Create `F/pages/MovimentacoesPage.jsx`: reads filters from `useSearchParams` (no params → `mesCorrente()`; `periodo=todos` → no dates), loads categories once (`categoriaApi.listar()`), loads list via `movimentacaoApi.listar`, shows navigation success message from `location.state`, loading/empty/error states, "Nova movimentação" link (passing search as `state.voltarPara`); replace the placeholder `movimentacoes` route in `F/App.jsx`; make T031 pass

**Checkpoint**: US1 + US2 funcionam (registrar e consultar/filtrar)

---

## Phase 5: User Story 3 - Resumo financeiro do período (Priority: P1)

**Goal**: total de receitas, total de despesas e saldo do período, calculados no banco, nunca
nulos, ignorando filtros de tipo/categoria (RF09, RN08–RN10, FR-012, FR-013, Clarification Q1).

**Independent Test**: com o cenário de novembro da spec (US3/AC1), `GET
/api/movimentacoes/resumo?dataInicio=2026-11-01&dataFim=2026-11-30` → `5800.50 / 1550.75 /
4249.75`; período vazio → `0 / 0 / 0`; `0.10 + 0.20` → `0.30`; saldo negativo. Pela UI: cartões de
resumo que não mudam ao filtrar tipo/categoria.

### Tests for User Story 3 ⚠️

- [X] T038 [P] [US3] Unit tests `BT/service/ResumoFinanceiroServiceTest.java` (Mockito on `totaisNoPeriodo`): saldo = receitas − despesas (`BigDecimal.compareTo`); negative saldo; missing limits replaced by `LocalDate.of(1, 1, 1)` and `LocalDate.of(9999, 12, 31)` while the response keeps `dataInicio`/`dataFim` as `null`; `dataInicio > dataFim` → `PeriodoInvalidoException`
- [X] T039 [P] [US3] Integration tests `BT/controller/MovimentacaoResumoIT.java`: critérios 13, 14, 15 with the spec data (nov: receitas 5000.00 + 800.50, despesas 350.75 + 1200.00; out: despesa 99.90) → `totalReceitas` 5800.50, `totalDespesas` 1550.75, `saldo` 4249.75 (compare as decimals); RN09 excludes 31/10; empty period → `0` (not `null`) in all three; `0.10 + 0.20` receitas → `0.30`; despesas > receitas → negative saldo; no params → whole history; only one limit → open period; `dataInicio > dataFim` → `400 PERIODO_INVALIDO`; `GET /api/movimentacoes/resumo` is not captured by `/{id}`
- [X] T040 [P] [US3] Frontend test `F/__tests__/ResumoFinanceiro.test.jsx` plus cases in `F/__tests__/MovimentacoesPage.test.jsx`: cards show `R$ 5.800,50`, `R$ 1.550,75`, `R$ 4.249,75`; negative saldo shows `-R$ 120,00` with class `saldo-negativo` and text "Saldo negativo" (not only color); legend "01/11/2026 a 30/11/2026" or "Todo o período"; changing tipo or categoria does NOT call `resumo` again, changing the period does (Clarification Q1)

### Implementation for User Story 3

- [X] T041 [US3] Create `B/service/ResumoFinanceiroService.java` (`@Service`, `@Transactional(readOnly = true)`): `ResumoFinanceiroResponse resumir(LocalDate dataInicio, LocalDate dataFim)` — validate period, apply sentinels `0001-01-01`/`9999-12-31` for missing limits, call `movimentacaoRepository.totaisNoPeriodo`, `saldo = receitas.subtract(despesas)`; make T038 pass
- [X] T042 [US3] Implement `GET /api/movimentacoes/resumo` (`dataInicio`, `dataFim` optional ISO dates) in `B/controller/MovimentacaoController.java` injecting `ResumoFinanceiroService`; make T039 pass
- [X] T043 [US3] Add `resumo({dataInicio, dataFim})` to `F/api/movimentacaoApi.js`
- [X] T044 [P] [US3] Create `F/components/ResumoFinanceiro.jsx`: three cards (Receitas, Despesas, Saldo) using `formatarMoeda`, saldo negative with class `saldo-negativo` + visible text "Saldo negativo", period legend; loading/error states
- [X] T045 [US3] Integrate `ResumoFinanceiro` at the top of `F/pages/MovimentacoesPage.jsx`, loading `movimentacaoApi.resumo` only with the period (effect depends on `dataInicio`/`dataFim` only); make T040 pass

**Checkpoint**: as três histórias P1 entregam o MVP completo (registrar, consultar, resumir)

---

## Phase 6: User Story 4 - Alterar movimentação (Priority: P2)

**Goal**: alterar descrição, valor, data, tipo e categoria com as mesmas validações, refletindo
no resumo (RF04, RN12, FR-014, FR-016).

**Independent Test**: `PUT` com novos valor/data → `200` mesmo id; despesa 350.75 → 420.00 altera
o resumo de novembro para despesas 1620.00; troca de tipo com categoria compatível → `200`;
incompatível → `400` sem alterar; valor ≤ 0 → `400` sem alterar; id inexistente → `404`.

### Tests for User Story 4 ⚠️

- [X] T046 [P] [US4] Unit tests `BT/service/MovimentacaoServiceAlteracaoTest.java`: updates all fields; DESPESA→RECEITA with RECEITA category accepted; with the old DESPESA category → `CategoriaIncompativelException` and entity unchanged; nonexistent category → `CategoriaReferenciadaInexistenteException`, entity unchanged; unknown id → `MovimentacaoNaoEncontradaException`
- [X] T047 [P] [US4] Integration tests `BT/controller/MovimentacaoAlteracaoIT.java`: critério 8 (valor 420.00, data 2026-11-12, same id); critério 16 (resumo of november before/after: despesas 1550.75 → 1620.00, saldo 4249.75 → 4180.50); type change with compatible category → `200`; incompatible → `400 CATEGORIA_INCOMPATIVEL` and data unchanged in DB; `valor` 0 → `400 VALIDACAO` and data unchanged; unknown id → `404`; moving the date out of the period removes it from that period's resumo
- [X] T048 [P] [US4] Add edit-mode tests to `F/__tests__/MovimentacaoFormPage.test.jsx`: loads the movimentação and pre-fills tipo, categoria, descrição, valor `350,75`, data; submits all fields via `alterar(id, …)`; navigates to `/movimentacoes` with "Movimentação atualizada com sucesso."; `404` shows "Movimentação não encontrada" with link to `/movimentacoes`

### Implementation for User Story 4

- [X] T049 [US4] Implement `@Transactional MovimentacaoResponse alterar(Long id, MovimentacaoRequest)` in `B/service/MovimentacaoService.java`: `buscarEntidade` → `buscarCategoriaReferenciada` → `validarCompatibilidade` → `movimentacao.alterar(...)` (all checks before mutating — no partial changes); make T046 pass
- [X] T050 [US4] Implement `PUT /api/movimentacoes/{id}` (`@Valid @RequestBody`, `200`) in `B/controller/MovimentacaoController.java`; make T047 pass
- [X] T051 [US4] Add `alterar(id, dados)` to `F/api/movimentacaoApi.js`
- [X] T052 [US4] Extend `F/pages/MovimentacaoFormPage.jsx` with edit mode (route param `id`): load via `buscarPorId`, pass `valoresIniciais` (valor formatted with comma) to `MovimentacaoForm`, save via `alterar`, navigate back preserving `state.voltarPara`; `404` → "Movimentação não encontrada" + link; register route `movimentacoes/:id/editar` in `F/App.jsx`; make T048 pass

**Checkpoint**: US1–US4 funcionando

---

## Phase 7: User Story 5 - Excluir movimentação (Priority: P2)

**Goal**: exclusão definitiva com confirmação, refletindo no resumo e liberando a exclusão da
categoria quando não houver mais movimentações (RF05, FR-015, FR-016, FR-026).

**Independent Test**: `DELETE` → `204` e `GET` → `404`; receita 800.50 excluída reduz receitas e
saldo de novembro em 800.50; id inexistente → `404`; após excluir a última movimentação de uma
categoria, `DELETE /api/categorias/{id}` → `204`.

### Tests for User Story 5 ⚠️

- [X] T053 [P] [US5] Unit tests `BT/service/MovimentacaoServiceExclusaoTest.java`: deletes an existing movimentação; unknown id → `MovimentacaoNaoEncontradaException` and `delete` never called
- [X] T054 [P] [US5] Integration tests `BT/controller/MovimentacaoExclusaoIT.java`: critério 9 (`204`, then `GET` → `404`); critério 16 (resumo of november: receitas 5800.50 → 5000.00, saldo 4249.75 → 3449.25 after deleting the 800.50 receita); unknown id → `404`; category with movimentações → `DELETE /api/categorias/{id}` `409 CATEGORIA_EM_USO`, and after deleting its last movimentação → `204`
- [X] T055 [P] [US5] Frontend test `F/__tests__/ExclusaoMovimentacao.test.jsx`: "Excluir" opens dialog `Deseja excluir a movimentação "Supermercado" de R$ 350,75?`; "Cancelar" does not call `excluir`; "Confirmar" calls `excluir(id)`, reloads list and resumo and shows "Movimentação excluída com sucesso."; `404` shows the backend `detail`

### Implementation for User Story 5

- [X] T056 [US5] Implement `@Transactional void excluir(Long id)` in `B/service/MovimentacaoService.java` (`buscarEntidade` → `delete`); make T053 pass
- [X] T057 [US5] Implement `DELETE /api/movimentacoes/{id}` returning `204 No Content` in `B/controller/MovimentacaoController.java`; make T054 pass
- [X] T058 [US5] Add `excluir(id)` to `F/api/movimentacaoApi.js`
- [X] T059 [US5] Wire deletion in `F/pages/MovimentacoesPage.jsx`: pass `onExcluir` to `MovimentacaoLista`, confirm with the reused `ConfirmacaoDialog`, call `movimentacaoApi.excluir`, then reload list **and** resumo and show "Movimentação excluída com sucesso."; on error show `detail`; make T055 pass

**Checkpoint**: todas as histórias funcionam de forma independente

---

## Phase 8: Polish & Cross-Cutting Concerns

- [X] T060 [P] Performance integration test `BT/controller/MovimentacaoDesempenhoIT.java`: seed 5.000 movimentações (via `saveAll`, spread over 24 months, both types, 4 categories); after one warm-up, `GET /api/movimentacoes?dataInicio=…&dataFim=…&tipo=DESPESA`, `GET /api/movimentacoes` (all) and `GET /api/movimentacoes/resumo` each complete in under 2 seconds (SC-005)
- [X] T061 Add to `BT/controller/MovimentacaoRegistroIT.java` a test that inserting directly via `jdbcTemplate` a movimentação with `categoria_id = 999999` raises `DataIntegrityViolationException` whose message contains `fk_movimentacao_categoria` and `is not present` — the exact strings the handler rule T016(c) relies on to answer `400 CATEGORIA_NAO_ENCONTRADA` when a category is deleted concurrently
- [X] T062 [P] Update `README.md`: section "API de movimentações" with the 6 endpoints and filters (link to `specs/002-gerenciamento-movimentacoes/contracts/movimentacoes-api.yaml`) and mention that the home page is Movimentações
- [X] T063 Review against the Constitution: no business rule in controllers/repositories; DTOs never expose entities; all money math uses `BigDecimal` (grep for `double`/`float` in `B/` and in `F/` totals — the frontend never sums money); no duplicated validation messages (constants); every endpoint has success and error integration tests
- [X] T064 Verify responsiveness at 360, 768 and 1280 px for `/movimentacoes`, `/movimentacoes/nova` and edit page (no horizontal scroll, cards below 768 px) — SC-007; adjust `F/index.css` if needed
- [X] T065 Run `cd backend && ./mvnw verify` (001 + 002 suites) and `cd frontend && npm test -- --run && npm run build && npx oxlint`; all must pass
- [X] T066 Execute `specs/002-gerenciamento-movimentacoes/quickstart.md` (API steps 1–20 and UI steps 1–6) against the running app and record any deviation — validado em 2026-12-01: passos 1–20 da API executados pelo agente; passos 1–6 da interface validados manualmente pelo usuário, sem desvios

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1 — conversão JS)**: sem dependências; bloqueia todo trabalho de **frontend**
  (o backend da Phase 2 pode começar em paralelo)
- **Foundational (Phase 2)**: backend independe da Phase 1; T019–T020 dependem da Phase 1
- **User Stories (Phases 3–7)**: dependem da Phase 2
- **Polish (Phase 8)**: depende de todas as histórias

### User Story Dependencies

- **US1 (P1)**: só Foundational. MVP de registro.
- **US2 (P1)**: só Foundational (testes semeiam dados via repositório); tela é destino do
  link "Ver movimentações" da US1 e do retorno da edição (US4).
- **US3 (P1)**: backend só Foundational; UI (T045) integra na `MovimentacoesPage` da US2 (T037).
- **US4 (P2)**: backend só Foundational; UI estende `MovimentacaoForm`/`MovimentacaoFormPage` da US1.
- **US5 (P2)**: backend só Foundational; UI estende `MovimentacoesPage` (US2/US3).

### Shared files (sequential edits, never [P] across stories)

`MovimentacaoService.java` (T017 → T024 → T032 → T049 → T056), `MovimentacaoController.java`
(T017 → T025 → T033 → T042 → T050 → T057), `movimentacaoApi.js` (T026 → T034 → T043 → T051 →
T058), `App.jsx` (T005 → T020 → T028 → T037 → T052), `MovimentacoesPage.jsx` (T037 → T045 →
T059), `MovimentacaoFormPage.jsx` (T028 → T052), `MovimentacaoFormPage.test.jsx` (T028 → T048),
`MovimentacoesPage.test.jsx` (T031 → T040), `MovimentacaoRegistroIT.java` (T022 → T061),
`MensagensValidacao.java` (T013), `GlobalExceptionHandler.java` (T016), `index.css` (T020 → T064).

### Within Each User Story

- Testes primeiro (falhando) → serviço → controller → API do frontend → componentes → página
- História completa (checkpoint) antes da próxima prioridade

### Parallel Opportunities

- Phase 1: T003–T006 em paralelo após T001–T002; backend da Phase 2 em paralelo com toda a Phase 1
- Phase 2: T008, T009, T011, T013, T014, T015, T018 em paralelo; T019 em paralelo com o backend
- Em cada história, as três tarefas de teste são [P]; trilhas backend e frontend em paralelo
- Componentes [P] (T035, T036, T044) em paralelo com o backend da mesma história

---

## Parallel Example: User Story 1

```bash
# Testes primeiro, juntos:
Task: "Unit tests BT/service/MovimentacaoServiceRegistroTest.java"
Task: "Integration tests BT/controller/MovimentacaoRegistroIT.java"
Task: "Frontend test F/__tests__/MovimentacaoForm.test.jsx"

# Depois, em trilhas paralelas:
Task: "registrar() em B/service/MovimentacaoService.java → POST no controller"
Task: "F/api/movimentacaoApi.js criar() → F/components/MovimentacaoForm.jsx"
```

## Parallel Example: User Story 2

```bash
Task: "Unit tests BT/service/MovimentacaoServiceConsultaTest.java"
Task: "Integration tests BT/controller/MovimentacaoConsultaIT.java"
Task: "Frontend test F/__tests__/MovimentacoesPage.test.jsx"
Task: "Create F/components/FiltrosMovimentacao.jsx"
Task: "Create F/components/MovimentacaoLista.jsx"
```

---

## Implementation Strategy

### MVP First

1. Phase 1 (conversão JS) + Phase 2 (base)
2. Phase 3 (US1 — registrar) → **validar**: `MovimentacaoRegistroIT` + quickstart passos 1–9
3. Phases 4–5 (US2 consultar/filtrar, US3 resumo) → MVP completo das três histórias P1

### Incremental Delivery

1. Conversão JS → regressão da 001 verde
2. Base → US1 → US2 → US3 (cada uma validada e demonstrável)
3. US4 (alterar) → US5 (excluir) → primeira versão completa de movimentações
4. Polish → quickstart completo, desempenho, responsividade

---

## Notes

- [P] tasks = different files, no dependencies
- [Story] label maps task to specific user story for traceability
- Each user story should be independently completable and testable
- Verify tests fail before implementing
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
- A conversão para JavaScript (Phase 1) não altera comportamento; qualquer falha nos testes da 001
  após a conversão deve ser corrigida antes de seguir
