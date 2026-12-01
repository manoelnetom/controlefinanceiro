---

description: "Task list for feature 003-dashboard-financeiro"
---

# Tasks: Dashboard Financeiro

**Input**: Design documents from `/specs/003-dashboard-financeiro/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/dashboard-api.yaml,
contracts/ui-rotas.md, quickstart.md

**Tests**: INCLUÍDOS — exigidos pela Constituição (Princípio IV) e pela spec (SC-006: todos os
cenários de aceitação verificados por testes automatizados). Em cada história, escreva os testes
primeiro e confirme que falham antes de implementar.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (US1–US4)
- Include exact file paths in descriptions

## Path Conventions

- `B/` = `backend/src/main/java/br/com/controlefinanceiro/`
- `BT/` = `backend/src/test/java/br/com/controlefinanceiro/`
- `F/` = `frontend/src/` (JavaScript/JSX)
- **Nenhuma entidade, tabela ou migração nova.** Somente leitura de `movimentacao`/`categoria`.
- Todos os valores monetários em `BigDecimal`; percentuais com escala 1.
- Reutilizar sem recriar: `ResumoFinanceiroService.resumir`, `MovimentacaoService.listar`,
  `IntegrationTestBase` (`salvarCategoria`, `salvarMovimentacao(descricao, valor, data, categoria)`),
  `formatarMoeda`, `formatarData`, `valorComSinal`, `Mensagem`, `MovimentacaoLista`, `extrairProblema`.

## Mapeamento das histórias (spec.md)

| Story | Título | Prioridade | Backend | Frontend |
|---|---|---|---|---|
| US1 | Ver os indicadores do mês | P1 🎯 MVP | `GET /api/dashboard/indicadores` | `IndicadoresMes`, `Variacao` |
| US2 | Escolher o mês analisado | P1 | (`mes` inválido → 400) | `SeletorDeMes`, URL `?mes=` |
| US3 | Evolução e composição dos gastos | P2 | `GET /api/dashboard/evolucao`, `GET /api/dashboard/despesas-por-categoria` | `GraficoEvolucao`, `DespesasPorCategoria` |
| US4 | Últimas movimentações | P3 | `GET /api/movimentacoes?…&limite=5` | `UltimasMovimentacoes` |

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: utilitários e configuração usados por todas as histórias

- [X] T001 [P] Create `B/config/RelogioConfig.java` (`@Configuration`) exposing `@Bean Clock relogio()` returning `Clock.systemDefaultZone()` (research R6 — mês corrente testável)
- [X] T002 [P] Write `F/__tests__/meses.test.js` then implement `F/utils/meses.js`: `mesCorrenteIso(hoje = new Date())` → `'AAAA-MM'`; `mesValido(texto)` true only for `/^\d{4}-(0[1-9]|1[0-2])$/`; `mesAnterior('2026-01')` → `'2025-12'`; `mesSeguinte('2026-12')` → `'2027-01'`; `periodoDoMes('2026-02')` → `{dataInicio: '2026-02-01', dataFim: '2026-02-28'}` (and `2028-02` → `29`, `2026-11` → `30`)
- [X] T003 [P] Extend `F/__tests__/formatadores.test.js` then `F/utils/formatadores.js` with: `formatarPercentual(25)` → `'25,0%'`, `formatarPercentual(-3.25)` → `'-3,3%'` (1 casa, vírgula); `nomeDoMes('2026-11')` → `'novembro de 2026'`; `nomeCurtoDoMes('2026-11')` → `'nov/2026'`; `formatarDiferenca(490.35)` → `'+R$ 490,35'`, `formatarDiferenca(-120)` → `'-R$ 120,00'`, `formatarDiferenca(0)` → `'R$ 0,00'`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: estrutura do dashboard que todas as histórias usam

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

- [X] T004 Create skeleton `B/service/DashboardService.java` (`@Service`, `@Transactional(readOnly = true)`, constructor-injected `ResumoFinanceiroService`, `MovimentacaoRepository`, `Clock`) with helper `YearMonth mesOuCorrente(YearMonth mes)` (null → `YearMonth.now(clock)`); and skeleton `B/controller/DashboardController.java` (`@RestController`, `@RequestMapping("/api/dashboard")`, no business rules)
- [X] T005 Extend `B/exception/GlobalExceptionHandler.java`: in `tratarParametroInvalido`, when `ex.getRequiredType() == YearMonth.class` return `400 REQUISICAO_INVALIDA` with detail `O parâmetro '{nome}' deve estar no formato AAAA-MM.` (limitation L2); add the case to `BT/exception/GlobalExceptionHandlerTest.java` (build a `MethodArgumentTypeMismatchException` with required type `YearMonth`)
- [X] T006 [P] Create `F/api/dashboardApi.js` (Axios `http` instance) with placeholder export `dashboardApi = {}` documenting the three endpoints of `contracts/dashboard-api.yaml` (methods are added per story)
- [X] T007 [P] Create hook `F/hooks/useBlocoDoDashboard.js`: `useBlocoDoDashboard(carregar, chave)` runs `carregar()` whenever `chave` changes, ignores stale responses, and returns `{dados, carregando, erro}` with `erro = extrairProblema(falha).detail`; each block uses its own instance so failures stay isolated (FR-017)
- [X] T008 Create `F/pages/DashboardPage.jsx`: reads `mes` from `useSearchParams` (`mesValido` → use it; otherwise `mesCorrenteIso()` without writing the URL — FR-005); renders title "Dashboard" and `nomeDoMes(mes)`; placeholder sections for the blocks; register route `dashboard` in `F/App.jsx`, change index to `<Navigate to="/dashboard" replace />`, and add "Dashboard" as the first `NavLink` in `F/components/Layout.jsx` (FR-014, L4); add `F/__tests__/DashboardPage.test.jsx` with: no `mes` → shows current month name (fake `Date` 2026-11-15); `?mes=2026-13` → current month, no error
- [X] T009 [P] Add dashboard base styles to `F/index.css`: `.dashboard-cabecalho` (wrap), `.bloco-dashboard` (card container with heading), `.variacao`, `.variacao-favoravel`/`.variacao-desfavoravel` (color + icon text), `.tabela-dados` (accessible table, full width, right-aligned numbers) — no horizontal scroll at 360 px
- [X] T010 Validate: `cd backend && ./mvnw verify` and `cd frontend && npm test -- --run && npm run build && npx oxlint` green (001/002 regression included)

**Checkpoint**: rota `/dashboard` é a página inicial e mostra o mês; backend pronto para os endpoints

---

## Phase 3: User Story 1 - Ver os indicadores do mês num relance (Priority: P1) 🎯 MVP

**Goal**: receitas, despesas e saldo do mês com comparação ao mês anterior (FR-001–FR-003,
FR-010–FR-012).

**Independent Test**: com outubro (receitas 5000.00, despesas 1240.60) e novembro (receitas
5800.50, despesas 1550.75), `GET /api/dashboard/indicadores?mes=2026-11` → receitas 5800.50
(+16.0, favorável), despesas 1550.75 (+25.0, desfavorável), saldo 4249.75 (diferença +490.35);
valores atuais idênticos a `GET /api/movimentacoes/resumo` do mesmo mês.

### Tests for User Story 1 ⚠️

> **NOTE: Write these tests FIRST, ensure they FAIL before implementation**

- [X] T011 [P] [US1] Unit tests `BT/service/DashboardServiceIndicadoresTest.java` (Mockito on `ResumoFinanceiroService`, fixed `Clock` at 2026-11-15): the spec example (16.0 / 25.0 / +490.35, tendências ALTA, favorável true/false/true); `anterior == 0` → `variacaoPercentual` null (also 0 → 0); queda de despesas → BAIXA + favorável true; iguais → ESTAVEL + favorável null; saldo anterior negativo → only `diferenca` (no percentage); `mes` null → uses November 2026 and resumes `2026-11-01..2026-11-30` and `2026-10-01..2026-10-31`; January → previous is December of the previous year; rounding `HALF_UP` scale 1 (e.g. 100 → 133.35 = 33.4)
- [X] T012 [P] [US1] Integration tests `BT/controller/DashboardIndicadoresIT.java`: US1/AC1–AC2 with the data above; **SC-002**: for the same month, `atual` values equal `totalReceitas`/`totalDespesas`/`saldo` of `GET /api/movimentacoes/resumo?dataInicio=2026-11-01&dataFim=2026-11-30`; US1/AC3 (previous month empty → `variacaoPercentual` null); US1/AC4 (negative saldo); US1/AC5 (empty month → zeros, never null); no `mes` → current month (inject a fixed `Clock` via `@TestConfiguration` or compare with `YearMonth.now()`)
- [X] T013 [P] [US1] Frontend tests `F/__tests__/IndicadoresMes.test.jsx`: renders `R$ 5.800,50`, `R$ 1.550,75`, `R$ 4.249,75`; receitas "▲ +16,0%" with text "favorável"; despesas "▲ +25,0%" with "desfavorável"; saldo "+R$ 490,35"; `variacaoPercentual` null → "sem base de comparação"; negative saldo → `-R$ 120,00`, class `saldo-negativo`, text "Saldo negativo"; all zero → message "Nenhuma movimentação em novembro de 2026." with link "Registrar movimentação" to `/movimentacoes/nova`; comparison text "em relação a outubro de 2026"

### Implementation for User Story 1

- [X] T014 [P] [US1] Create in `B/dto/`: enum `Tendencia { ALTA, BAIXA, ESTAVEL }`; records `IndicadorResponse(BigDecimal atual, BigDecimal anterior, BigDecimal variacaoPercentual, Tendencia tendencia, Boolean favoravel)`, `IndicadorSaldoResponse(BigDecimal atual, BigDecimal anterior, BigDecimal diferenca, Tendencia tendencia, Boolean favoravel)`, `IndicadoresMesResponse(YearMonth mes, IndicadorResponse receitas, IndicadorResponse despesas, IndicadorSaldoResponse saldo)` (data-model.md)
- [X] T015 [US1] Implement `IndicadoresMesResponse indicadores(YearMonth mes)` in `B/service/DashboardService.java`: call `resumoFinanceiroService.resumir(m.atDay(1), m.atEndOfMonth())` for the month and `m.minusMonths(1)`; variation `(atual − anterior) / anterior × 100` with `MathContext.DECIMAL64` then `setScale(1, HALF_UP)`, null when `anterior.signum() == 0`; tendência from `compareTo`; favorável: receitas ALTA, despesas BAIXA, saldo `diferenca > 0`, ESTAVEL → null; `diferenca = atual − anterior` (research R2); make T011 pass
- [X] T016 [US1] Implement `GET /api/dashboard/indicadores` (`@RequestParam(required = false) YearMonth mes`) in `B/controller/DashboardController.java`; make T012 pass
- [X] T017 [US1] Add `indicadores(mes)` → `GET /api/dashboard/indicadores?mes=` to `F/api/dashboardApi.js`
- [X] T018 [P] [US1] Create `F/components/dashboard/Variacao.jsx`: props `{percentual, diferenca, tendencia, favoravel, mesAnterior}`; renders ▲/▼/= + `formatarPercentual` (or `formatarDiferenca` for saldo), "sem base de comparação" when `percentual === null` and no `diferenca`, text "favorável"/"desfavorável" (visually and for screen readers) and "em relação a {nomeDoMes(mesAnterior)}" (FR-012)
- [X] T019 [US1] Create `F/components/dashboard/IndicadoresMes.jsx`: three cards Receitas/Despesas/Saldo (reuse `.resumo`/`.cartao-resumo`), values with `formatarMoeda`, `Variacao` under each, negative saldo with `saldo-negativo` + "Saldo negativo", empty month message with link (FR-010); loading/error via props; make T013 pass
- [X] T020 [US1] Integrate in `F/pages/DashboardPage.jsx` with `useBlocoDoDashboard(() => dashboardApi.indicadores(mes), mes)`; extend `F/__tests__/DashboardPage.test.jsx`: calls `indicadores('2026-11')` for `?mes=2026-11`; API error shows `role="alert"` inside the indicators block

**Checkpoint**: MVP — dashboard mostra os indicadores do mês com comparação

---

## Phase 4: User Story 2 - Escolher o mês analisado (Priority: P1)

**Goal**: navegação mês a mês, seleção de mês/ano e "Mês atual", com o mês na URL
(FR-004, FR-005; Clarification Q1 — sem intervalo livre).

**Independent Test**: em `?mes=2026-11`, "Mês anterior" → URL `?mes=2026-10` e todos os blocos
recarregam para outubro; selecionar março/2026 → `?mes=2026-03`; "Mês atual" volta ao mês
corrente; `?mes=2026-13` abre o mês corrente; API recusa `mes=2026-13` com `400`.

### Tests for User Story 2 ⚠️

- [X] T021 [P] [US2] Frontend tests `F/__tests__/SeletorDeMes.test.jsx`: "‹ Mês anterior" calls `onChange('2026-10')` from `'2026-11'`; "Próximo mês ›" from `'2026-12'` → `'2027-01'`; selecting month "março" and year 2026 → `onChange('2026-03')`; "Mês atual" disabled when already on the current month; year options = current year ± 5 plus the selected year; there is no date-range input (Clarification Q1)
- [X] T022 [P] [US2] Extend `F/__tests__/DashboardPage.test.jsx`: clicking "Mês anterior" updates the URL to `?mes=2026-10` and calls `dashboardApi.indicadores('2026-10')`; "Mês atual" returns to the current month; title shows "outubro de 2026"
- [X] T023 [P] [US2] Add to `BT/controller/DashboardIndicadoresIT.java`: `?mes=2026-13` and `?mes=11-2026` → `400 REQUISICAO_INVALIDA` with detail "O parâmetro 'mes' deve estar no formato AAAA-MM."; future month `?mes=2030-01` → `200` with zeros

### Implementation for User Story 2

- [X] T024 [US2] Create `F/components/dashboard/SeletorDeMes.jsx`: props `{mes, onChange}`; buttons "‹ Mês anterior", "Próximo mês ›", "Mês atual"; `<select>` "Mês" (janeiro…dezembro) and `<select>` "Ano"; uses `mesAnterior`/`mesSeguinte`/`mesCorrenteIso`; make T021 pass
- [X] T025 [US2] Integrate `SeletorDeMes` in `F/pages/DashboardPage.jsx`: `onChange` writes `?mes=` via `setSearchParams` (keeps history), all blocks keyed by `mes` reload; make T022 pass

**Checkpoint**: US1 + US2 — indicadores de qualquer mês, com navegação e URL compartilhável

---

## Phase 5: User Story 3 - Evolução e composição dos gastos (Priority: P2)

**Goal**: evolução dos 6 meses e despesas por categoria com top 5 + "Outras", percentuais somando
100,0, gráficos acessíveis e links para Movimentações (FR-006–FR-008, FR-013; research R3, R5, R8).

**Independent Test**: `GET /api/dashboard/evolucao?mes=2026-11` → 6 meses (2026-06…2026-11) com
zeros nos vazios; `GET /api/dashboard/despesas-por-categoria?mes=2026-11` → Moradia 1200.00
(77.4) e Alimentação 350.75 (22.6); com 7 categorias → 5 + "Outras", Σ valor = total, Σ % = 100.0.

### Tests for User Story 3 ⚠️

- [X] T026 [P] [US3] Unit tests `BT/service/ParticipacaoCategoriasTest.java` for the pure class: 2 categories → 77.4 / 22.6 (largest remainder); 7 categories → first 5 kept + "Outras" with `categoriaId` null, `quantidadeAgrupada` 2 and `valor` = exact BigDecimal sum of the two smallest; `Σ valor == total` and `Σ percentual == 100.0` for 3 equal values (33.4/33.3/33.3 — tie broken by list order); exactly 5 categories → no "Outras"; empty input → empty list
- [X] T027 [P] [US3] Unit tests `BT/service/DashboardServiceEvolucaoTest.java` (Mockito on `totaisMensaisPorTipo`): returns exactly 6 months in chronological order ending at `mes`; missing months/tipos → zero; `saldo = receitas − despesas` per month; window crossing the year (`mes=2026-03` → 2025-10…2026-03); repository called with `2026-06-01` and `2026-11-30` for `mes=2026-11`
- [X] T028 [P] [US3] Integration tests `BT/controller/DashboardEvolucaoIT.java` (US3/AC1): data in June and November 2026 only → 6 items with July–October zero, June receitas 4000.00; future and empty months; values of November equal the `/api/movimentacoes/resumo` of November (consistency with 002)
- [X] T029 [P] [US3] Integration tests `BT/controller/DashboardDespesasPorCategoriaIT.java` (US3/AC2, FR-007): November with Moradia 1200.00 and Alimentação 350.75 → order, values and 77.4 / 22.6, `totalDespesas` 1550.75 equal to resumo `totalDespesas`; receitas are ignored; 7 expense categories → 6 items with "Outras"; month without despesas → `totalDespesas` 0 and `categorias` []
- [X] T030 [P] [US3] Frontend tests `F/__tests__/GraficoEvolucao.test.jsx` and `F/__tests__/DespesasPorCategoria.test.jsx`: evolution renders `role="img"` with `aria-label` "Evolução de junho a novembro de 2026" and a data table with 6 rows (Mês, Receitas, Despesas, Saldo in `R$`); legend with text "Receitas"/"Despesas"; composition shows name, `R$ 1.200,00`, `77,4%` in order, each category is a link to `/movimentacoes?categoriaId=4&dataInicio=2026-11-01&dataFim=2026-11-30`, "Outras (2 categorias)" without link; empty → "Nenhuma despesa em novembro de 2026."

### Implementation for User Story 3

- [X] T031 [P] [US3] Create projections `B/dto/TotalMensalPorTipo.java(Integer ano, Integer mes, TipoMovimentacao tipo, BigDecimal total)` (ajustado na análise — U2) and `B/dto/TotalPorCategoria.java(Long categoriaId, String nome, BigDecimal total)`, and response records `B/dto/MesResumo.java(YearMonth mes, BigDecimal receitas, BigDecimal despesas, BigDecimal saldo)`, `B/dto/EvolucaoMensalResponse.java(YearMonth mesFinal, List<MesResumo> meses)`, `B/dto/ParticipacaoCategoria.java(Long categoriaId, String nome, BigDecimal valor, BigDecimal percentual, int quantidadeAgrupada)`, `B/dto/DespesasPorCategoriaResponse.java(YearMonth mes, BigDecimal totalDespesas, List<ParticipacaoCategoria> categorias)`
- [X] T032 [US3] Add to `B/repository/MovimentacaoRepository.java` (keep existing methods): `@Query` `List<TotalMensalPorTipo> totaisMensaisPorTipo(LocalDate inicio, LocalDate fim)` = `select new …TotalMensalPorTipo(year(m.data), month(m.data), m.tipo, sum(m.valor)) from Movimentacao m where m.data between :inicio and :fim group by year(m.data), month(m.data), m.tipo`; and `List<TotalPorCategoria> despesasPorCategoria(LocalDate inicio, LocalDate fim)` = `select new …TotalPorCategoria(c.id, c.nome, sum(m.valor)) from Movimentacao m join m.categoria c where m.tipo = …TipoMovimentacao.DESPESA and m.data between :inicio and :fim group by c.id, c.nome order by sum(m.valor) desc, c.nome asc` (research R3, R5)
- [X] T033 [US3] Create pure class `B/service/ParticipacaoCategorias.java` with static `List<ParticipacaoCategoria> calcular(List<TotalPorCategoria> totais)`: keep up to 5; with 6+ categories, 6th item "Outras" = BigDecimal sum of the remaining original values (`categoriaId` null, `quantidadeAgrupada` = count); percentages by largest remainder in tenths (`valor × 1000 / total`, floor, distribute remaining tenths by largest remainder, ties by list order), scale 1, summing exactly 100.0; total 0 → empty; make T026 pass
- [X] T034 [US3] Implement in `B/service/DashboardService.java`: `EvolucaoMensalResponse evolucao(YearMonth mes)` (window `mes.minusMonths(5).atDay(1)`…`mes.atEndOfMonth()`, fill 6 months with zeros, saldo per month) and `DespesasPorCategoriaResponse despesasPorCategoria(YearMonth mes)` (`totalDespesas` = BigDecimal sum of the query totals; `ParticipacaoCategorias.calcular`); make T027 pass
- [X] T035 [US3] Implement `GET /api/dashboard/evolucao` and `GET /api/dashboard/despesas-por-categoria` (`YearMonth mes` optional) in `B/controller/DashboardController.java`; make T028 and T029 pass
- [X] T036 [US3] Add `evolucao(mes)` and `despesasPorCategoria(mes)` to `F/api/dashboardApi.js`
- [X] T037 [P] [US3] Create `F/components/dashboard/GraficoEvolucao.jsx`: SVG grouped columns (receitas/despesas per month, heights proportional to the largest value, month label `nomeCurtoDoMes`, saldo text under each group), legend with text, `role="img"` + `aria-label`; below it `<table className="tabela-dados">` with the same data (the chart is hidden and the table shown below 768 px via CSS) — no chart library (research R8)
- [X] T038 [P] [US3] Create `F/components/dashboard/DespesasPorCategoria.jsx`: horizontal bars (width = percentual) with name, `formatarMoeda(valor)` and `formatarPercentual(percentual)`; category name as `Link` to `/movimentacoes?categoriaId=&dataInicio=&dataFim=` from `periodoDoMes(mes)`; "Outras ({n} categorias)" plain text; empty message; make T030 pass together with T037
- [X] T039 [US3] Integrate both blocks in `F/pages/DashboardPage.jsx` (each with its own `useBlocoDoDashboard` keyed by `mes`) and add chart styles to `F/index.css` (`.grafico-evolucao` hidden < 768 px with table visible; bar colors for receita/despesa matching the existing badges)

**Checkpoint**: US1–US3 — indicadores, navegação, evolução e composição

---

## Phase 6: User Story 4 - Ver as últimas movimentações (Priority: P3)

**Goal**: as 5 movimentações mais recentes do mês, somente leitura, com "Ver todas" (FR-009;
limitações L1 e L3).

**Independent Test**: mês com 8 movimentações → `GET /api/movimentacoes?dataInicio=…&dataFim=…&limite=5`
retorna as 5 mais recentes na ordem da listagem; `limite=0`/`51` → `400 VALIDACAO`; sem `limite`
a listagem é idêntica à da 002; no dashboard, o bloco mostra 5 itens sem ações e "Ver todas".

### Tests for User Story 4 ⚠️

- [X] T040 [P] [US4] Add to `BT/service/MovimentacaoServiceConsultaTest.java`: `listar(filtro, 5)` uses `findAll(Specification, Pageable)` with `PageRequest.of(0, 5, Sort.by(desc data, desc id))`; `listar(filtro, null)` keeps using `findAll(Specification, Sort)` (unchanged behavior)
- [X] T041 [P] [US4] Integration tests `BT/controller/MovimentacaoUltimasIT.java`: 8 movements in November → `limite=5` returns the 5 most recent (data desc, id desc) with `categoriaNome`; `limite=0` and `limite=51` → `400 VALIDACAO` with `campo` `limite`; without `limite` → all 8 (002 regression)
- [X] T042 [P] [US4] Frontend tests `F/__tests__/UltimasMovimentacoes.test.jsx`: calls `movimentacaoApi.listar({dataInicio: '2026-11-01', dataFim: '2026-11-30', limite: 5})`; renders items with `formatarData` and `+ R$`/`- R$`; no "Editar"/"Excluir" buttons; link "Ver todas" to `/movimentacoes?dataInicio=2026-11-01&dataFim=2026-11-30`; empty month → "Nenhuma movimentação neste mês."

### Implementation for User Story 4

- [X] T043 [US4] Add to `B/repository/MovimentacaoRepository.java`: `@Override @EntityGraph(attributePaths = "categoria") Page<Movimentacao> findAll(Specification<Movimentacao> especificacao, Pageable paginacao)`
- [X] T044 [US4] Change `B/service/MovimentacaoService.java` so `listar(FiltroMovimentacoes filtro, Integer limite)` uses the pageable query when `limite != null` (same validations, specifications and order); keep `listar(FiltroMovimentacoes)` delegating with `null`; make T040 pass
- [X] T045 [US4] Add `@RequestParam(required = false) @Min(value = 1, message = "O limite deve estar entre 1 e 50.") @Max(value = 50, message = "O limite deve estar entre 1 e 50.") Integer limite` to `GET /api/movimentacoes` in `B/controller/MovimentacaoController.java` (annotate the controller with `@Validated`; map `HandlerMethodValidationException`/`ConstraintViolationException` to `400 VALIDACAO` with `erros[{campo: "limite", mensagem}]` in `B/exception/GlobalExceptionHandler.java` if not already mapped); make T041 pass
- [X] T046 [US4] In `F/api/movimentacaoApi.js`, `listar` also forwards `limite` (omitted when empty); add prop `somenteLeitura` (default `false`) to `F/components/MovimentacaoLista.jsx` that hides the actions column (limitation L3) — existing 002 tests must still pass
- [X] T047 [US4] Create `F/components/dashboard/UltimasMovimentacoes.jsx` (uses `MovimentacaoLista` with `somenteLeitura`, "Ver todas" link, empty message) and integrate it in `F/pages/DashboardPage.jsx` with its own `useBlocoDoDashboard` keyed by `mes`; make T042 pass

**Checkpoint**: todas as histórias funcionam de forma independente

---

## Phase 7: Polish & Cross-Cutting Concerns

- [X] T048 [P] Integration test `BT/controller/DashboardConsistenciaIT.java` (SC-005, FR-015): after `PUT` and `DELETE` of movements via `/api/movimentacoes`, the three dashboard endpoints immediately reflect the change (indicadores, evolução of the month and composição)
- [X] T049 [P] Performance integration test `BT/controller/DashboardDesempenhoIT.java` (SC-004): 5.000 movimentações over 24 months and 8 categories; after warm-up, each of `/api/dashboard/indicadores`, `/evolucao`, `/despesas-por-categoria` and `/api/movimentacoes?…&limite=5` completes in under 1 second, and the four together in under 2 seconds
- [X] T050 [P] Frontend test in `F/__tests__/DashboardPage.test.jsx` for FR-017: when `dashboardApi.evolucao` fails, the error appears only in the evolution block and the indicators, composition and latest movements still render
- [X] T051 [P] Update `README.md`: dashboard as home page, section "API do dashboard" with the 3 endpoints (`?mes=AAAA-MM`) and the `limite` parameter, link to `specs/003-dashboard-financeiro/contracts/dashboard-api.yaml`
- [X] T052 Review against the Constitution: no business rule in controllers or frontend (variations, percentages and "Outras" only in `DashboardService`/`ParticipacaoCategorias`); no `double`/`float` in `B/`; no new entity/migration; no new dependency in `frontend/package.json` or `backend/pom.xml`
- [X] T053 Verify responsiveness at 360, 768 and 1280 px for `/dashboard` (SC-001: indicators visible without scrolling at 360 px; evolution as table below 768 px; no horizontal scroll); adjust `F/index.css` if needed
- [X] T054 Run `cd backend && ./mvnw verify` (001 + 002 + 003) and `cd frontend && npm test -- --run && npm run build && npx oxlint`; all must pass
- [X] T055 Execute `specs/003-dashboard-financeiro/quickstart.md` (API steps 1–11 and UI steps 1–8) against the running app and record any deviation — validado em 2026-12-01: passos 1–11 da API executados pelo agente (passos 7/8 reordenados — I1); passos 1–8 da interface validados manualmente pelo usuário, sem desvios

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: sem dependências
- **Foundational (Phase 2)**: depende da Phase 1 — BLOQUEIA as histórias
- **User Stories (Phases 3–6)**: dependem da Phase 2
- **Polish (Phase 7)**: depende de todas as histórias

### User Story Dependencies

- **US1 (P1)**: só Foundational. MVP.
- **US2 (P1)**: só Foundational; o teste de recarga (T022) usa o bloco de indicadores da US1 (T020).
- **US3 (P2)**: backend só Foundational; UI integra na `DashboardPage` (T008).
- **US4 (P3)**: backend estende a 002 (independente das outras histórias); UI integra na `DashboardPage`.

### Shared files (sequential edits, never [P] across stories)

`DashboardService.java` (T004 → T015 → T034), `DashboardController.java` (T004 → T016 → T035),
`MovimentacaoRepository.java` (T032 → T043), `GlobalExceptionHandler.java` (T005 → T045),
`dashboardApi.js` (T006 → T017 → T036), `DashboardPage.jsx` (T008 → T020 → T025 → T039 → T047),
`DashboardPage.test.jsx` (T008 → T020 → T022 → T050), `index.css` (T009 → T039 → T053),
`DashboardIndicadoresIT.java` (T012 → T023), `formatadores.js` (T003).

### Within Each User Story

- Testes primeiro (falhando) → DTOs/consultas → serviço → controller → API do frontend →
  componentes → página
- História completa (checkpoint) antes da próxima prioridade

### Parallel Opportunities

- Phase 1: T001, T002, T003 em paralelo
- Phase 2: T006, T007, T009 em paralelo com o backend (T004, T005)
- Em cada história, os testes [P] em paralelo; trilhas backend e frontend em paralelo
- US3: T031 e os componentes T037/T038 em paralelo com as consultas/serviço
- US4 (backend) pode ser feita em paralelo com US3 por outra pessoa (arquivos diferentes, exceto
  `MovimentacaoRepository.java` — respeitar T032 → T043)

---

## Parallel Example: User Story 1

```bash
# Testes primeiro, juntos:
Task: "Unit tests BT/service/DashboardServiceIndicadoresTest.java"
Task: "Integration tests BT/controller/DashboardIndicadoresIT.java"
Task: "Frontend tests F/__tests__/IndicadoresMes.test.jsx"

# Depois, em trilhas paralelas:
Task: "DTOs em B/dto/ → DashboardService.indicadores → GET /api/dashboard/indicadores"
Task: "F/components/dashboard/Variacao.jsx → IndicadoresMes.jsx"
```

## Parallel Example: User Story 3

```bash
Task: "Unit tests BT/service/ParticipacaoCategoriasTest.java"
Task: "Unit tests BT/service/DashboardServiceEvolucaoTest.java"
Task: "Integration tests BT/controller/DashboardEvolucaoIT.java"
Task: "Integration tests BT/controller/DashboardDespesasPorCategoriaIT.java"
Task: "Create F/components/dashboard/GraficoEvolucao.jsx"
Task: "Create F/components/dashboard/DespesasPorCategoria.jsx"
```

---

## Implementation Strategy

### MVP First

1. Phase 1 + Phase 2 (dashboard como página inicial)
2. Phase 3 (US1 — indicadores) → **validar**: `DashboardIndicadoresIT` + quickstart passos 1–4
3. Phase 4 (US2 — mês) → MVP completo das histórias P1

### Incremental Delivery

1. Setup + Foundational → página `/dashboard`
2. US1 → US2 (P1) → demonstrável
3. US3 (evolução e composição) → US4 (últimas movimentações)
4. Polish → consistência, desempenho, responsividade, quickstart

---

## Notes

- [P] tasks = different files, no dependencies
- [Story] label maps task to specific user story for traceability
- Each user story should be independently completable and testable
- Verify tests fail before implementing
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
- O dashboard é somente leitura: nenhuma tarefa cria entidade, tabela, migração ou cache

---

## Phase 8: Convergence

- [X] T056 Verify and guarantee the layout with the maximum supported value (R$ 9.999.999.999.999,99) in the indicator cards, the evolution table and the category bars at 360 px and 1280 px (no overflow, no horizontal scroll), adjusting `F/index.css` if needed and adding a rendering test in `F/__tests__/IndicadoresMes.test.jsx` that shows `R$ 9.999.999.999.999,99` per spec Edge Case "valores muito altos" (partial)
- [X] T057 Update the design documents to match the implemented decisions taken from `/speckit-analyze`: `data-model.md` and T031's projection use `Integer ano, Integer mes` (U2); `plan.md` source tree lists `DashboardServiceIndicadoresTest`, `DashboardServiceEvolucaoTest`, `DashboardConsistenciaIT`, `SeletorDeMes.test.jsx` and `meses.test.js` instead of `DashboardServiceTest.java` (I2) and states that the category bars are the accessible text alternative, without a separate table (I3); `spec.md` US2/AC2 reads "seleciona" instead of "confirma" (A1) per Constitution II (documentos atualizados) (contradicts)
