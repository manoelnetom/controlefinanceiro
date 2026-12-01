---

description: "Task list for feature 004-relatorios-financeiros"
---

# Tasks: Relatórios Financeiros

**Input**: Design documents from `/specs/004-relatorios-financeiros/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/relatorios-api.yaml,
contracts/ui-rotas.md, quickstart.md

**Tests**: INCLUÍDOS — Constituição (Princípio IV) e spec (SC-006: os 12 critérios verificados por
testes automatizados). Em cada história, escreva os testes primeiro e confirme que falham.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (US1–US6)
- Include exact file paths in descriptions

## Path Conventions

- `B/` = `backend/src/main/java/br/com/controlefinanceiro/` · `BT/` = `backend/src/test/java/br/com/controlefinanceiro/`
- `F/` = `frontend/src/` (JavaScript/JSX)
- **Nenhuma entidade, tabela ou migração nova.** BigDecimal ponta a ponta (inclusive nos arquivos exportados).
- Filtros (`dataInicio`, `dataFim` obrigatórios; `tipo`, `categoriaId` opcionais) valem para **todas** as seções e exportações (Clarification Q1).
- Reutilizar: `MovimentacaoSpecifications`, `MovimentacaoService.validarPeriodo`, `CategoriaReferenciadaInexistenteException`,
  `MovimentacaoRepository.findAll(Specification, Pageable|Sort)`, `MovimentacaoResponse`, `IntegrationTestBase`,
  `useBlocoDoDashboard`, `formatadores.js`, `Mensagem`, `MovimentacaoLista somenteLeitura`.

## Mapeamento das histórias (spec.md)

| Story | Título | Prioridade | Endpoint | Frontend |
|---|---|---|---|---|
| US1 | Resumo do período | P1 🎯 MVP | `GET /api/relatorios/resumo` | `ResumoRelatorio`, período + atalhos |
| US2 | Receitas e despesas por categoria | P1 | `GET /api/relatorios/categorias` | `CategoriasRelatorio` |
| US3 | Filtros por tipo e categoria | P2 | (todos) | tipo/categoria em `FiltrosRelatorio` |
| US4 | Detalhamento | P2 | `GET /api/relatorios/movimentacoes` | `DetalhamentoRelatorio` |
| US5 | Comparação entre períodos | P2 | `GET /api/relatorios/comparacao` | `ComparacaoPeriodos` |
| US6 | Exportação CSV/PDF | P3 | `GET /api/relatorios/exportacao.csv`, `.pdf` | `ExportacaoRelatorio` |

---

## Phase 1: Setup (Shared Infrastructure)

- [X] T001 Add to `backend/pom.xml` the dependency `com.github.librepdf:openpdf` (latest stable 2.x; check the Java package used by that version — `org.openpdf` in 2.x or `com.lowagie` in 1.x — and use it consistently); run `./mvnw -q dependency:resolve` (research R8; justified in plan Complexity Tracking)
- [X] T002 [P] Write `F/__tests__/periodos.test.js` then implement `F/utils/periodos.js` (all receive `hoje = new Date()`, return `{dataInicio, dataFim}` ISO): `esteMes` (15/11/2026 → 2026-11-01..2026-11-30), `mesAnterior` (→ 2026-10-01..2026-10-31; janeiro → dezembro do ano anterior), `ultimos3Meses` (→ 2026-09-01..2026-11-30, the 3 civil months ending in the current one), `esteAno` (→ 2026-01-01..2026-12-31) (FR-003a)
- [X] T003 [P] Create `F/utils/download.js` with `salvarArquivo(blob, nomePadrao, contentDisposition)` that extracts `filename="…"` from `Content-Disposition` (fallback `nomePadrao`), creates an object URL, clicks a temporary `<a download>` and revokes the URL; test it in `F/__tests__/download.test.js` (mock `URL.createObjectURL`)

---

## Phase 2: Foundational (Blocking Prerequisites)

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

### Extrações para reuso sem duplicação (limitações L1, L2)

- [X] T004 [P] Write `BT/service/DistribuicaoPercentualTest.java` then create `B/service/DistribuicaoPercentual.java` (final, package-private static `List<BigDecimal> emPercentuais(List<BigDecimal> valores)`): largest remainder in tenths (`valor × 1000 / total`, `RoundingMode.DOWN` scale 12, floor, distribute remaining tenths by largest remainder, ties by list order), returns scale-1 percentages summing exactly 100.0; total 0 → all zero. Tests: 1200.00/350.75 → 77.4/22.6; 3 equal → 33.4/33.3/33.3; 5000.00/800.50 → 86.2/13.8; empty list → empty
- [X] T005 Refactor `B/service/ParticipacaoCategorias.java` to delegate its percentage distribution to `DistribuicaoPercentual.emPercentuais` (remove the private `distribuirDecimos`); `BT/service/ParticipacaoCategoriasTest.java` and the 003 ITs must stay green (L1)
- [X] T006 [P] Write `BT/service/CalculoVariacaoTest.java` then create `B/service/CalculoVariacao.java` with static `BigDecimal percentual(BigDecimal atual, BigDecimal referencia)` = `(atual − referencia) × 100 / |referencia|` (`MathContext.DECIMAL64`, then `setScale(1, HALF_UP)`), `null` when `referencia.signum() == 0`. Tests: 1550.75 vs 1240.60 → 25.0; 4249.75 vs 3759.40 → 13.0; 100.00 vs −200.00 → 150.0; −300 vs −200 → −50.0; 133.35 vs 100 → 33.4; reference 0 → null
- [X] T007 Refactor `B/service/DashboardService.java` to use `CalculoVariacao.percentual` instead of its private `variacaoPercentual` (remove it); `BT/service/DashboardServiceIndicadoresTest.java` and 003 ITs must stay green (L2 — positive bases give identical results)

### Filtro, validação e esqueletos

- [X] T008 [P] Create record `B/dto/FiltroRelatorio.java(LocalDate dataInicio, LocalDate dataFim, TipoMovimentacao tipo, Long categoriaId)` (plain record, no Bean Validation annotations — it is built by the controller from individual `@RequestParam`s, research R1) with method `Specification<Movimentacao> especificacao()` combining `MovimentacaoSpecifications.doTipo/daCategoria/aPartirDe/ate`
- [X] T009 Create skeleton `B/service/RelatorioService.java` (`@Service`, `@Transactional(readOnly = true)`, injects `RelatorioRepository`, `MovimentacaoRepository`, `CategoriaRepository`) with `void validar(FiltroRelatorio)` → `MovimentacaoService.validarPeriodo(dataInicio, dataFim)` (`PERIODO_INVALIDO`) and, when `categoriaId != null && !categoriaRepository.existsById(...)`, `CategoriaReferenciadaInexistenteException`; skeleton `B/repository/RelatorioRepository.java` (plain interface) + `B/repository/RelatorioRepositoryImpl.java` (`@Repository`, `@PersistenceContext EntityManager`); skeleton `B/controller/RelatorioController.java` (`@RestController`, `@RequestMapping("/api/relatorios")`) where every endpoint declares individual params exactly like `MovimentacaoController` of 002 — `@RequestParam LocalDate dataInicio`, `@RequestParam LocalDate dataFim` (required), `@RequestParam(required = false) TipoMovimentacao tipo`, `@RequestParam(required = false) Long categoriaId` — and builds `new FiltroRelatorio(...)` (do NOT use `@ModelAttribute`/`@Valid` record binding: conversion errors would become `VALIDACAO` with English messages instead of `TIPO_INVALIDO`/`REQUISICAO_INVALIDA`)
- [X] T009a Write `BT/controller/ParametroObrigatorioIT.java` (or add to `RelatorioResumoIT`) then add to `B/exception/GlobalExceptionHandler.java` an `@ExceptionHandler(MissingServletRequestParameterException.class)` → `400 VALIDACAO`, title "Dados inválidos", `erros[{campo: <nome do parâmetro>, mensagem}]` with messages `dataInicio` → "A data inicial é obrigatória.", `dataFim` → "A data final é obrigatória.", `secao` → "A seção é obrigatória.", other → "O parâmetro '<nome>' é obrigatório." (today this exception falls into the generic 500 handler — analysis I2); also let `RegraNegocioException` carry optional `List<ErroCampo> erros` that the handler includes in the response (needed by T043); 001–003 suites must stay green
- [X] T010 [P] Frontend base: `F/api/relatorioApi.js` (empty object documenting `contracts/relatorios-api.yaml`); `F/pages/RelatoriosPage.jsx` reading `dataInicio`/`dataFim`/`tipo`/`categoriaId`/`referenciaInicio`/`referenciaFim`/`pagina` from `useSearchParams` (missing period → `periodos.esteMes()` without rewriting the URL — FR-003) and rendering title "Relatórios" with the period "01/11/2026 a 30/11/2026"; route `relatorios` in `F/App.jsx`; NavLink "Relatórios" in `F/components/Layout.jsx`; base styles in `F/index.css` (`.relatorio-secoes`, reuse `.bloco-dashboard`, `.tabela-rolavel`); test in `F/__tests__/RelatoriosPage.test.jsx` (no params → current month)
- [X] T011 Validate: `cd backend && ./mvnw verify` (001–003 green after T005/T007) and `cd frontend && npm test -- --run && npm run build && npx oxlint`

**Checkpoint**: extrações feitas sem regressão; rota `/relatorios` no ar

---

## Phase 3: User Story 1 - Resumo do período escolhido (Priority: P1) 🎯 MVP

**Goal**: totais, saldo e quantidades de qualquer intervalo de datas (RF01, RF02; FR-001–FR-005, FR-003a).

**Independent Test**: com a massa do quickstart, `GET /api/relatorios/resumo?dataInicio=2026-10-15&dataFim=2026-11-30`
→ receitas 5800.50 (2), despesas 1550.75 (3), saldo 4249.75 — igual a `/api/movimentacoes/resumo`.

### Tests for User Story 1 ⚠️

- [X] T012 [P] [US1] Unit tests `BT/service/RelatorioServiceResumoTest.java` (Mockito on `RelatorioRepository`): both types present; only one type → other is 0 and quantity 0; none → zeros; `saldo = receitas − despesas`; period inverted → `PeriodoInvalidoException`; nonexistent category → `CategoriaReferenciadaInexistenteException`
- [X] T013 [P] [US1] Integration tests `BT/controller/RelatorioResumoIT.java`: spec US1/AC1 (15/10–30/11: receitas 800.50 (1), despesas 1550.75 (2), saldo −750.25 with the spec data); **SC-002**: without tipo/categoria, totals and saldo equal `GET /api/movimentacoes/resumo` for 4 different periods; single day; empty period → zeros and quantities 0; `dataInicio > dataFim` → `400 PERIODO_INVALIDO`; missing `dataInicio` → `400 VALIDACAO` campo `dataInicio` "A data inicial é obrigatória."; bad date format → `400 REQUISICAO_INVALIDA`
- [X] T014 [P] [US1] Frontend tests `F/__tests__/ResumoRelatorio.test.jsx` and atalhos in `F/__tests__/FiltrosRelatorio.test.jsx`: five cards (`R$ 800,50`, `R$ 1.550,75`, `-R$ 750,25` with "Saldo negativo", quantities `1` and `2`); empty → "Nenhuma movimentação no período."; clicking "Mês anterior"/"Últimos 3 meses"/"Este ano" fills "De"/"Até" and calls `onChange` with the dates of T002 (fake Date 2026-11-15)

### Implementation for User Story 1

- [X] T015 [P] [US1] Create projection `B/dto/TotalPorTipo.java(TipoMovimentacao tipo, BigDecimal total, Long quantidade)` and response `B/dto/ResumoRelatorioResponse.java(LocalDate dataInicio, LocalDate dataFim, TipoMovimentacao tipo, Long categoriaId, BigDecimal totalReceitas, BigDecimal totalDespesas, BigDecimal saldo, long quantidadeReceitas, long quantidadeDespesas)`
- [X] T016 [US1] Implement `List<TotalPorTipo> totaisPorTipo(Specification<Movimentacao>)` in `B/repository/RelatorioRepositoryImpl.java` with Criteria API: `CriteriaQuery<TotalPorTipo>`, `root` of `Movimentacao`, `where(especificacao.toPredicate(root, query, cb))`, `multiselect(root.get("tipo"), cb.sum(root.get("valor")), cb.count(root))`, `groupBy(root.get("tipo"))` (research R2)
- [X] T017 [US1] Implement `ResumoRelatorioResponse resumo(FiltroRelatorio)` in `B/service/RelatorioService.java` (validate → `totaisPorTipo(filtro.especificacao())` → missing types as `BigDecimal.ZERO`/0 → `saldo = receitas.subtract(despesas)`); make T012 pass
- [X] T018 [US1] Implement `GET /api/relatorios/resumo` in `B/controller/RelatorioController.java`; make T013 pass
- [X] T019 [US1] Add `resumo(filtros)` to `F/api/relatorioApi.js` (omits empty params)
- [X] T020 [P] [US1] Create `F/components/relatorios/AtalhosPeriodo.jsx` (buttons "Este mês", "Mês anterior", "Últimos 3 meses", "Este ano") and `F/components/relatorios/FiltrosRelatorio.jsx` (date inputs "De"/"Até" + atalhos; `onChange({dataInicio, dataFim})`)
- [X] T021 [P] [US1] Create `F/components/relatorios/ResumoRelatorio.jsx` (5 cards reusing `.resumo`/`.cartao-resumo`; negative saldo class + text; empty message); make T014 pass
- [X] T022 [US1] Integrate in `F/pages/RelatoriosPage.jsx`: filters write the URL (resetting `pagina`), resumo block with `useBlocoDoDashboard(() => relatorioApi.resumo(filtros), chave)`; extend `F/__tests__/RelatoriosPage.test.jsx` (calls `resumo` with URL dates; API error shown inside the block)

**Checkpoint**: MVP — resumo de qualquer período

---

## Phase 4: User Story 2 - Receitas e despesas por categoria (Priority: P1)

**Goal**: todas as categorias por tipo com valor, quantidade e percentual (RF03, RF04; FR-006, FR-007).

**Independent Test**: novembro/2026 → despesas Moradia 1200.00 · 1 · 77.4, Alimentação 350.75 · 2 · 22.6;
receitas Salário 86.2, Freelance 13.8; Σ valor = total e Σ % = 100.0 por tipo.

### Tests for User Story 2 ⚠️

- [X] T023 [P] [US2] Unit tests `BT/service/RelatorioServiceCategoriasTest.java`: splits rows by tipo keeping order; percentages via `DistribuicaoPercentual` per tipo; totals = Σ valores; no "Outras" even with 30 categories (Σ % = 100.0); type without rows → empty list and total 0
- [X] T024 [P] [US2] Integration tests `BT/controller/RelatorioCategoriasIT.java`: US2/AC1–AC4 with the quickstart data; order by value desc then name asc (tie); quantity per category; Σ checks (SC-003); only despesas → `receitas: []`; renamed category shows the new name
- [X] T025 [P] [US2] Frontend test `F/__tests__/CategoriasRelatorio.test.jsx`: two sections with bars and table (`Moradia`, `R$ 1.200,00`, `1`, `77,4%`); empty section messages "Nenhuma despesa no período." / "Nenhuma receita no período."; clicking a category calls `onSelecionarCategoria(id)`; in `F/__tests__/RelatoriosPage.test.jsx`, a failing `categorias` call shows the error `detail` only inside the categories block (FR-022)

### Implementation for User Story 2

- [X] T026 [P] [US2] Create projection `B/dto/TotalCategoriaTipo.java(Long categoriaId, String nome, TipoMovimentacao tipo, BigDecimal total, Long quantidade)` and responses `B/dto/CategoriaRelatorio.java(Long categoriaId, String nome, BigDecimal valor, long quantidade, BigDecimal percentual)`, `B/dto/CategoriasRelatorioResponse.java(BigDecimal totalReceitas, BigDecimal totalDespesas, List<CategoriaRelatorio> receitas, List<CategoriaRelatorio> despesas)`
- [X] T027 [US2] Implement `List<TotalCategoriaTipo> totaisPorCategoria(Specification<Movimentacao>)` in `B/repository/RelatorioRepositoryImpl.java` (join `categoria`, multiselect id, nome, tipo, sum, count; group by categoria id, nome, tipo; order by sum desc, nome asc)
- [X] T028 [US2] Implement `CategoriasRelatorioResponse categorias(FiltroRelatorio)` in `B/service/RelatorioService.java`; make T023 pass
- [X] T029 [US2] Implement `GET /api/relatorios/categorias` in `B/controller/RelatorioController.java`; make T024 pass
- [X] T030 [US2] Add `categorias(filtros)` to `F/api/relatorioApi.js`; create `F/components/relatorios/CategoriasRelatorio.jsx` (despesas then receitas; horizontal CSS bars width = percentual + accessible table with Categoria, Valor, Qtd., %; category name as button calling `onSelecionarCategoria`); integrate in `F/pages/RelatoriosPage.jsx` (selecting a category sets `categoriaId` in the URL); make T025 pass

**Checkpoint**: US1 + US2 — MVP das histórias P1

---

## Phase 5: User Story 3 - Filtrar por tipo e categoria (Priority: P2)

**Goal**: filtros de tipo e categoria aplicados a todas as seções e refletidos na URL (RF08; FR-008).

**Independent Test**: `tipo=DESPESA` → resumo com receitas 0 e `receitas: []` nas categorias; `categoriaId=Alimentação`
→ despesas 350.75 (2) em todas as seções; categoria inexistente → 400.

### Tests for User Story 3 ⚠️

- [X] T031 [P] [US3] Integration tests `BT/controller/RelatorioFiltrosIT.java`: tipo filter on resumo (receitas 0/0, despesas 1550.75/3, saldo −1550.75) and categorias (`receitas: []`); categoria filter on resumo and categorias; tipo RECEITA + categoria de despesa → zeros/empty, `200`; `categoriaId=999999` → `400 CATEGORIA_NAO_ENCONTRADA`; `tipo=XYZ` → `400 TIPO_INVALIDO`
- [X] T032 [P] [US3] Frontend tests in `F/__tests__/FiltrosRelatorio.test.jsx` and `F/__tests__/RelatoriosPage.test.jsx`: Tipo and Categoria selects (categories of the chosen type only); changing them writes `tipo`/`categoriaId` to the URL and reloads all sections; with `tipo=DESPESA` the receitas cards and section are hidden

### Implementation for User Story 3

- [X] T033 [US3] Extend `F/components/relatorios/FiltrosRelatorio.jsx` with selects Tipo (Todos/Receitas/Despesas) and Categoria (loads `categoriaApi.listar()`; filtered by tipo; clears incompatible category); in `F/components/relatorios/ResumoRelatorio.jsx` and `CategoriasRelatorio.jsx` hide the other type's cards/section when `tipo` is set; when the URL brings an incompatible tipo × categoria pair, sections show their empty messages (no error); make T031 (already green via `FiltroRelatorio.especificacao()`) and T032 pass

**Checkpoint**: filtros valem para todas as seções

---

## Phase 6: User Story 4 - Detalhamento das movimentações (Priority: P2)

**Goal**: tabela paginada (50) das movimentações do relatório, também a partir de uma categoria (RF06; FR-009, FR-010).

**Independent Test**: 120 movimentações no período → página 0 com 50 itens, `totalItens` 120, `totalPaginas` 3;
filtro por categoria → só ela; soma das linhas = totais.

### Tests for User Story 4 ⚠️

- [X] T034 [P] [US4] Integration tests `BT/controller/RelatorioMovimentacoesIT.java`: 120 rows → pages 0/1/2 sizes 50/50/20, order data desc/id desc, `totalItens` 120, `totalPaginas` 3; categoria filter (quickstart: 2 items); empty period → `itens: []`, `totalPaginas` 0; `pagina=-1` → `400 VALIDACAO`; Σ valor of all pages = resumo totals
- [X] T035 [P] [US4] Frontend test `F/__tests__/DetalhamentoRelatorio.test.jsx`: renders read-only list, "Página 1 de 3 · 120 movimentações", next/previous buttons call `onMudarPagina`, empty message; API error shown inside the block (FR-022)

### Implementation for User Story 4

- [X] T036 [P] [US4] Create `B/dto/PaginaMovimentacoes.java(List<MovimentacaoResponse> itens, int pagina, int tamanhoPagina, long totalItens, int totalPaginas)`
- [X] T037 [US4] Implement `PaginaMovimentacoes movimentacoes(FiltroRelatorio, int pagina)` in `B/service/RelatorioService.java` using `movimentacaoRepository.findAll(filtro.especificacao(), PageRequest.of(pagina, 50, Sort.by(desc data, desc id)))`; and `GET /api/relatorios/movimentacoes` with `@RequestParam(defaultValue = "0") @Min(value = 0, message = "A página deve ser maior ou igual a zero.") int pagina` in `B/controller/RelatorioController.java`; make T034 pass
- [X] T038 [US4] Add `movimentacoes(filtros, pagina)` to `F/api/relatorioApi.js`; create `F/components/relatorios/DetalhamentoRelatorio.jsx` (`MovimentacaoLista somenteLeitura` + pagination); integrate in `F/pages/RelatoriosPage.jsx` (`pagina` in the URL; category selection from US2 reloads it filtered); make T035 pass

**Checkpoint**: números conferíveis linha a linha

---

## Phase 7: User Story 5 - Comparar dois períodos (Priority: P2)

**Goal**: dois resumos com os mesmos filtros, diferenças absolutas e percentuais; referência sugerida (RF05; FR-011–FR-014).

**Independent Test**: novembro × referência sugerida (02/10–31/10) → receitas +800.50 (+16.0), despesas +310.15 (+25.0),
saldo +490.35 (+13.0); referência vazia → percentuais `null`.

### Tests for User Story 5 ⚠️

- [X] T039 [P] [US5] Unit tests `BT/service/PeriodoUtilTest.java` (`anteriorDeMesmaDuracao`: 01/11–30/11 → 02/10–31/10; single day 15/11 → 14/11–14/11; 01/01/2026–31/03/2026 (90 days) → 03/10/2025–31/12/2025) and `BT/service/ComparacaoServiceTest.java` (uses the same filter for both periods; differences and `CalculoVariacao`; reference absent → suggested; only one reference date → validation error)
- [X] T040 [P] [US5] Integration tests `BT/controller/RelatorioComparacaoIT.java`: US5/AC1 (explicit periods) and suggested reference (quickstart step 6), AC2 (reference empty → `percentual` null, `absoluta` = analyzed values), AC3 (negative reference saldo → sign follows improvement), filters applied to both periods (RN07), only `referenciaInicio` → `400 VALIDACAO` with `erros[0].campo = "referenciaFim"` and mensagem "Informe as duas datas do período de referência." (and vice versa)
- [X] T041 [P] [US5] Frontend test `F/__tests__/ComparacaoPeriodos.test.jsx`: shows suggested reference dates returned by the API, chart `role="img"` + table with both periods, differences `+R$ 490,35` and `+13,0%`, "sem base de comparação" when `percentual` null; editing reference dates calls `onMudarReferencia`; API error shown inside the block (FR-022)

### Implementation for User Story 5

- [X] T042 [P] [US5] Create `B/service/PeriodoUtil.java` (`anteriorDeMesmaDuracao(LocalDate inicio, LocalDate fim)` returning a record `Periodo(LocalDate inicio, LocalDate fim)`) and DTOs `B/dto/Diferenca.java(BigDecimal absoluta, BigDecimal percentual)`, `B/dto/ComparacaoPeriodosResponse.java(ResumoRelatorioResponse analisado, ResumoRelatorioResponse referencia, Diferenca receitas, Diferenca despesas, Diferenca saldo)`
- [X] T043 [US5] Create `B/service/ComparacaoService.java` (`comparar(FiltroRelatorio, LocalDate referenciaInicio, LocalDate referenciaFim)`: both or none reference dates (else throw new `B/exception/ReferenciaIncompletaException.java` — subclass of `RegraNegocioException`, status 400, codigo `VALIDACAO`, title "Dados inválidos", `erros[{campo: <the missing one>, mensagem: "Informe as duas datas do período de referência."}]`, using the `erros` support from T009a), suggestion via `PeriodoUtil`, two `relatorioService.resumo(...)` with the same tipo/categoria, `Diferenca(analisado − referencia, CalculoVariacao.percentual(...))` for receitas, despesas, saldo); `GET /api/relatorios/comparacao` in `B/controller/RelatorioController.java`; make T039 and T040 pass
- [X] T044 [US5] Add `comparacao(filtros, referencia)` to `F/api/relatorioApi.js`; create `F/components/relatorios/ComparacaoPeriodos.jsx` (reference date inputs prefilled with the API response, SVG grouped columns analyzed × reference for receitas/despesas/saldo — negative saldo below a zero line —, table with values, difference and variation); integrate in `F/pages/RelatoriosPage.jsx` (`referenciaInicio`/`referenciaFim` in the URL only when edited by the user); make T041 pass

**Checkpoint**: comparação funcional

---

## Phase 8: User Story 6 - Exportar o relatório (Priority: P3)

**Goal**: CSV por seção e PDF completo com tabelas e gráficos, com os mesmos valores da tela (RF07; FR-015–FR-018;
Clarifications Q2, Q3).

**Independent Test**: para novembro/2026, o CSV de categorias e o texto do PDF contêm exatamente os valores do JSON de
`/categorias` e `/resumo`; filtros respeitados; período vazio exportado com zeros.

### Tests for User Story 6 ⚠️

- [X] T045 [P] [US6] Unit tests `BT/exportacao/FormatoBrasileiroTest.java` (`moeda(1234.5)` → `R$ 1.234,50`, `moeda(−750.25)` → `-R$ 750,25`, `numeroCsv(9999999999999.99)` → `9999999999999,99`, `percentual(77.4)` → `77,4`, `data(2026-11-05)` → `05/11/2026`) and `BT/exportacao/CsvRelatorioWriterTest.java` (BOM `\uFEFF` first, header per section, `;` separator, CRLF, `1200,00`, `77,4`, field `Padaria; "café"` → `"Padaria; ""café"""`, accents preserved, Tipo column "Despesa"/"Receita" (never `DESPESA`); resumo CSV contains rows "Período", "Filtros" and "Gerado em" (FR-016); empty period: resumo with zeros and quantities 0, categorias and movimentacoes with header only (US6/AC3))
- [X] T046 [P] [US6] Unit test `BT/exportacao/PdfRelatorioWriterTest.java`: generated bytes start with `%PDF`; text extracted with OpenPDF's `PdfReader` + `PdfTextExtractor` contains "Relatório financeiro", "01/11/2026 a 30/11/2026", "R$ 5.800,50", "R$ 1.550,75", "Moradia", "77,4%", "Comparação" (when reference present) and a movement description from page 2 when there are > 1 page of movements; empty period → "Nenhuma movimentação no período."
- [X] T047 [P] [US6] Integration tests `BT/controller/RelatorioExportacaoIT.java`: `exportacao.csv?secao=resumo|categorias|movimentacoes` → `200`, `text/csv;charset=UTF-8`, `Content-Disposition` attachment with `relatorio-<secao>-2026-11-01_2026-11-30.csv`; **critério 10**: parse the CSV and compare each value with the JSON of `/resumo`, `/categorias` and all pages of `/movimentacoes` for the same filters (with and without `tipo`/`categoriaId`); `exportacao.pdf` → `application/pdf`, text equals JSON values; `secao=graficos` → `400 REQUISICAO_INVALIDA` "Seção inválida. Valores aceitos: resumo, categorias, movimentacoes."; missing `secao` → `400 VALIDACAO` campo `secao` "A seção é obrigatória."; missing `dataInicio` on both exports → `400 VALIDACAO`; invalid period → `400`
- [X] T048 [P] [US6] Frontend test `F/__tests__/ExportacaoRelatorio.test.jsx`: "Exportar PDF" and "Exportar CSV" (with section select) call `relatorioApi.exportar('pdf'|'csv', filtros, secao)` and `salvarArquivo`; button shows "Gerando…" disabled while pending; API error shows the `detail`

### Implementation for User Story 6

- [X] T049 [P] [US6] Create `B/exportacao/FormatoBrasileiro.java` (static, BigDecimal/LocalDate only, no `double`): `moeda`, `numeroCsv` (`setScale(2, HALF_UP).toPlainString()` with `.`→`,`), `percentual`, `data`, `periodo(inicio, fim)` → `01/11/2026 a 30/11/2026`, `filtros(tipo, nomeCategoria)` → `Tipo: Despesas · Categoria: Alimentação` or `Sem filtros`
- [X] T050 [US6] Create `B/dto/SecaoCsv.java` enum (`RESUMO`, `CATEGORIAS`, `MOVIMENTACOES` with `fromParametro(String)` throwing a `RegraNegocioException` subclass → `400 REQUISICAO_INVALIDA` "Seção inválida. Valores aceitos: resumo, categorias, movimentacoes.") and `B/exportacao/CsvRelatorioWriter.java` (`byte[] escrever(SecaoCsv, ResumoRelatorioResponse, CategoriasRelatorioResponse, List<MovimentacaoResponse>, String descricaoFiltros)`; UTF-8 with BOM, `;`, CRLF, quoting rules of research R7; tables of data-model.md; Tipo labels "Despesa"/"Receita"; resumo includes "Período", "Filtros", "Gerado em" (DD/MM/AAAA HH:mm, from the injected `Clock` of `RelogioConfig`)); make T045 pass
- [X] T051 [US6] Create `B/exportacao/PdfRelatorioWriter.java` with OpenPDF: A4 portrait; header (title "Relatório financeiro", period, filters, "Gerado em DD/MM/AAAA HH:mm" from the injected `Clock`); Tipo shown as "Despesa"/"Receita"; resumo table; despesas and receitas by category (table + horizontal bars drawn with `PdfContentByte` rectangles in the app colors, labels in text); comparação (table + grouped columns, when present); movements table with repeated header row (`setHeaderRows(1)`); empty messages; make T046 pass
- [X] T052 [US6] Add to `B/service/RelatorioService.java` `List<MovimentacaoResponse> todasMovimentacoes(FiltroRelatorio)` (no pagination, same order) and implement `GET /api/relatorios/exportacao.csv` (`@RequestParam String secao`) and `GET /api/relatorios/exportacao.pdf` (optional reference) in `B/controller/RelatorioController.java`, returning `ResponseEntity<byte[]>` with the right `Content-Type` and `Content-Disposition` (`ContentDisposition.attachment().filename(..., UTF_8)`); the data comes from the same service methods used by the JSON endpoints; make T047 pass
- [X] T053 [US6] Add `exportar(formato, filtros, secao, referencia)` to `F/api/relatorioApi.js` (`responseType: 'blob'`, returns `{blob, contentDisposition}`; for blob errors, read the Problem Details JSON from the blob); create `F/components/relatorios/ExportacaoRelatorio.jsx` and integrate in `F/pages/RelatoriosPage.jsx`; make T048 pass

**Checkpoint**: todas as histórias funcionam

---

## Phase 9: Polish & Cross-Cutting Concerns

- [X] T054 [P] Add link "Ver relatório do mês" to `F/pages/DashboardPage.jsx` → `/relatorios?dataInicio=<1º dia>&dataFim=<último dia>` of the dashboard month (test in `F/__tests__/DashboardPage.test.jsx`)
- [X] T055 [P] Performance integration test `BT/controller/RelatorioDesempenhoIT.java` (SC-005): 5.000 movements over 24 months and 8 categories; after warm-up, `/resumo`, `/categorias`, `/comparacao`, `/movimentacoes` each < 2 s; `exportacao.csv?secao=movimentacoes` and `exportacao.pdf` for the whole range each < 5 s
- [X] T056 [P] Update `README.md` with "Relatórios" in the features list and a section "API de relatórios" (6 endpoints, filters, CSV/PDF), linking `specs/004-relatorios-financeiros/contracts/relatorios-api.yaml`
- [X] T057 Review against the Constitution: rules only in services (controllers/writers only format); no `double`/`float` in `B/`; no duplicated percentage/variation logic (grep `distribuirDecimos`, `variacaoPercentual` → none); only one new dependency (OpenPDF) recorded in plan Complexity Tracking; no new entity/migration
- [X] T058 Verify responsiveness of `/relatorios` at 360, 768 and 1280 px, including maximum values (R$ 9.999.999.999.999,99) and 30 categories — no page-level horizontal scroll; adjust `F/index.css`
- [X] T059 Run `cd backend && ./mvnw verify` (001–004) and `cd frontend && npm test -- --run && npm run build && npx oxlint`; all green
- [X] T060 Execute `specs/004-relatorios-financeiros/quickstart.md` (API 1–15, UI 1–8) against the running app; open the exported CSV in a spreadsheet and the PDF in a viewer; record deviations

---

## Dependencies & Execution Order

### Phase Dependencies

- Setup (1) → Foundational (2) → histórias (3–8) → Polish (9)
- T005/T007 (refatorações da 003) exigem T004/T006 e devem manter a suíte da 003 verde antes de seguir
- T009a (handler de parâmetro ausente e `erros` em `RegraNegocioException`) precede T013, T043 e T047

### User Story Dependencies

- **US1 (P1)**: Foundational. MVP.
- **US2 (P1)**: Foundational (usa `DistribuicaoPercentual`); UI integra na página da US1.
- **US3 (P2)**: backend já embutido no `FiltroRelatorio` (T008); depende de US1/US2 para ter seções a filtrar.
- **US4 (P2)**: Foundational; seleção de categoria liga com US2.
- **US5 (P2)**: usa `resumo` da US1 e `CalculoVariacao` (T006).
- **US6 (P3)**: usa os métodos de US1, US2, US4 e US5.

### Shared files (sequential edits)

`RelatorioService.java` (T009 → T017 → T028 → T037 → T052), `RelatorioController.java` (T009 → T018 → T029 → T037 → T043 → T052),
`RelatorioRepositoryImpl.java` (T009 → T016 → T027), `relatorioApi.js` (T010 → T019 → T030 → T038 → T044 → T053),
`RelatoriosPage.jsx` (T010 → T022 → T030 → T033 → T038 → T044 → T053), `RelatoriosPage.test.jsx` (T010 → T022 → T032),
`GlobalExceptionHandler.java` (T009a), `FiltrosRelatorio.jsx` (T020 → T033), `FiltrosRelatorio.test.jsx` (T014 → T032), `index.css` (T010 → T058).

### Parallel Opportunities

- Phase 1: T002, T003 em paralelo com T001
- Phase 2: T004, T006, T008, T010 em paralelo; T005 após T004; T007 após T006
- Em cada história os testes [P] em paralelo; DTOs e componentes [P] em paralelo com o backend
- US4 e US5 (backend) podem andar em paralelo após US1

---

## Parallel Example: User Story 1

```bash
Task: "Unit tests BT/service/RelatorioServiceResumoTest.java"
Task: "Integration tests BT/controller/RelatorioResumoIT.java"
Task: "Frontend tests F/__tests__/ResumoRelatorio.test.jsx and FiltrosRelatorio.test.jsx"
Task: "Create F/components/relatorios/AtalhosPeriodo.jsx and FiltrosRelatorio.jsx"
Task: "Create F/components/relatorios/ResumoRelatorio.jsx"
```

## Parallel Example: User Story 6

```bash
Task: "Unit tests BT/exportacao/FormatoBrasileiroTest.java and CsvRelatorioWriterTest.java"
Task: "Unit test BT/exportacao/PdfRelatorioWriterTest.java"
Task: "Integration tests BT/controller/RelatorioExportacaoIT.java"
Task: "Frontend test F/__tests__/ExportacaoRelatorio.test.jsx"
```

---

## Implementation Strategy

### MVP First

1. Setup + Foundational (extrações sem regressão)
2. US1 (resumo) → validar (`RelatorioResumoIT`, quickstart 1–2)
3. US2 (categorias) → MVP P1 completo

### Incremental Delivery

1. US3 filtros → US4 detalhamento → US5 comparação (P2)
2. US6 exportação (P3)
3. Polish: link do dashboard, desempenho, responsividade, quickstart

---

## Notes

- [P] tasks = different files, no dependencies
- [Story] label maps task to specific user story for traceability
- Verify tests fail before implementing; commit after each logical group
- Nenhuma tarefa cria entidade, tabela, migração ou cache; a única dependência nova é o OpenPDF (T001)

## Phase 10: Convergence

- [X] T061 Write `frontend/src/__tests__/relatorioApi.test.js` (mock `http.get`) covering `relatorioApi.exportar`: CSV sends `secao` and omits empty filters, PDF sends `referenciaInicio`/`referenciaFim`, returns `{ blob, contentDisposition }`, and an error whose `response.data` is a Blob with Problem Details JSON is rethrown with `response.data` parsed (so `extrairProblema(...).detail` works) per T053 / FR-022 / Constitution IV (partial)
- [X] T062 Add to `backend/src/test/java/br/com/controlefinanceiro/service/ComparacaoServiceTest.java` the edge case "ambos os períodos com zero": all `absoluta` = 0 and all `percentual` = null per spec Edge Cases (partial)
- [X] T063 Document in `specs/004-relatorios-financeiros/contracts/ui-rotas.md` that changing the analyzed period (dates or shortcuts) removes `referenciaInicio`/`referenciaFim` and `pagina` from the URL (the reference goes back to the suggestion), while tipo/categoria changes keep the reference per FR-021 / Constitution II (partial)
