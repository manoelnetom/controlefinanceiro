# Implementation Plan: Dashboard Financeiro

**Branch**: `003-dashboard-financeiro` | **Date**: 2026-12-01 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/003-dashboard-financeiro/spec.md`

**Note**: This template is filled in by the `/speckit-plan` command; its definition describes the execution workflow.

## Summary

Dashboard somente leitura, sem novas entidades nem migrações, que consolida dados de
`movimentacao`/`categoria`. O backend ganha um `DashboardService` + `DashboardController`
(`/api/dashboard/indicadores`, `/evolucao`, `/despesas-por-categoria`, todos com `?mes=AAAA-MM`):
os indicadores **reutilizam** o `ResumoFinanceiroService` da 002 para o mês e o anterior (mesmo
cálculo, SC-002), a evolução e a composição usam **duas novas consultas agregadas** no
`MovimentacaoRepository`, e as últimas movimentações **reutilizam** `GET /api/movimentacoes` com
um parâmetro opcional `limite`. O frontend (React + JavaScript) ganha a rota `/dashboard?mes=`
(nova página inicial) com quatro blocos que carregam em paralelo e falham de forma independente,
gráficos em SVG/CSS próprios com tabelas acessíveis, e reutiliza formatadores, `Mensagem` e
`MovimentacaoLista`. Detalhes e limitações da implementação anterior em [research.md](./research.md).

## Technical Context

**Language/Version**: Backend Java 21 (release 21) · Frontend JavaScript (React 19, JSX)

**Primary Dependencies**: Spring Boot 4.1.x (webmvc, data-jpa, validation) · React Router 8, Axios,
Vite — **nenhuma dependência nova** (gráficos em SVG/CSS — research R8)

**Storage**: PostgreSQL 17 — somente leitura; **nenhuma tabela, coluna ou migração nova**; índice
existente `idx_movimentacao_data_id`

**Testing**: JUnit 5 + Mockito; MockMvc + Testcontainers (`IntegrationTestBase`); Vitest + React
Testing Library

**Target Platform**: Servidor JVM + navegadores modernos (desktop e mobile)

**Project Type**: Aplicação web (frontend e backend independentes)

**Performance Goals**: dashboard completo ≤ 2 s e troca de mês ≤ 1 s com 5.000 movimentações (SC-004)

**Constraints**: BigDecimal em todos os cálculos; percentuais com 1 casa somando 100,0; período
sempre mês civil (Clarification Q1); sem cache (FR-015); pt-BR, `R$`, `DD/MM/AAAA`

**Scale/Scope**: usuário único; 3 endpoints novos + 1 parâmetro opcional; 1 página com 4 blocos

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio / Regra | Verificação | Status |
|---|---|---|
| I. Simplicidade | Sem entidades, migrações ou dependências novas; gráficos em SVG/CSS; reaproveitamento da 002 | ✅ |
| II. Orientado por especificações | Spec clarificada (Q1, Q2); plano rastreia FR/SC | ✅ |
| III. Camadas | `DashboardController` (HTTP) → `DashboardService` (regras: variação, 6 meses, "Outras", percentuais) → `MovimentacaoRepository` (consultas); variações **não** ficam no frontend | ✅ |
| IV. Qualidade e testes | Unitários das regras de cálculo, integração de todos os endpoints (sucesso e erro), consistência com a 002, frontend, regressão 001/002 | ✅ |
| V. Integridade | Somente leitura; BigDecimal; soma exata em "Outras"; erros padronizados | ✅ |
| VI. UX e padrões brasileiros | "O dashboard DEVE destacar saldo, receitas e despesas do período selecionado" → cartões no topo; `R$`, percentuais com vírgula, meses por extenso; distinção por cor **e** sinal/rótulo | ✅ |
| VII. Evolução incremental | Sobre 001/002 validadas; P1 (indicadores + mês) antes de P2/P3 | ✅ |
| Seção 4 — "consultar relatórios e indicadores financeiros mensais" | Indicadores mensais e evolução; relatórios detalhados ficam para funcionalidade futura (Clarification Q2) | ✅ |

**Re-check pós-design (Phase 1)**: ✅ — data-model, contratos e quickstart mantêm as regras acima.

### Alterações em código existente (justificadas — "não modificar sem justificativa")

| Arquivo | Alteração | Justificativa |
|---|---|---|
| `repository/MovimentacaoRepository.java` | + `findAll(Specification, Pageable)` com `@EntityGraph`; + `totaisMensaisPorTipo`; + `despesasPorCategoria` | L1 e consultas agregadas novas (R3, R4, R5); métodos existentes inalterados |
| `service/MovimentacaoService.java` | `listar` aceita `limite` opcional | L1 — últimas 5 sem endpoint redundante; sem `limite` o comportamento é idêntico |
| `controller/MovimentacaoController.java` | `@RequestParam(required = false) @Min(1) @Max(50) Integer limite` | L1 |
| `exception/GlobalExceptionHandler.java` | caso `YearMonth` em `MethodArgumentTypeMismatchException` | L2 — mensagem clara para `mes` inválido |
| `frontend/src/App.jsx`, `components/Layout.jsx` | rota `/dashboard`, `/` → `/dashboard`, item "Dashboard" | FR-014 (L4) |
| `frontend/src/components/MovimentacaoLista.jsx` | prop opcional `somenteLeitura` | L3 — dashboard somente leitura; padrão mantém o comportamento |
| `frontend/src/api/movimentacaoApi.js` | `listar` repassa `limite` | L1 |
| `frontend/src/utils/formatadores.js`, `index.css` | + utilitários de mês/percentual; + estilos do dashboard | FR-011, FR-016 |

`ResumoFinanceiroService`, entidades, migrações, contratos de categorias e regras da 002 **não mudam**.

## Project Structure

### Documentation (this feature)

```text
specs/003-dashboard-financeiro/
├── plan.md              # Este arquivo
├── research.md          # Phase 0 (inventário do existente, limitações L1–L4, decisões R1–R11)
├── data-model.md        # Phase 1 (modelos calculados; nenhuma entidade nova)
├── quickstart.md        # Phase 1
├── contracts/
│   ├── dashboard-api.yaml   # OpenAPI 3.1 (3 endpoints + alteração compatível da listagem)
│   └── ui-rotas.md          # Rotas, blocos, estados, acessibilidade
├── checklists/requirements.md
└── tasks.md             # Phase 2 (/speckit-tasks — ainda não criado)
```

### Source Code (repository root)

Legenda: `+` novo · `~` alterado · sem marca = reutilizado sem alteração.

```text
backend/src/main/java/br/com/controlefinanceiro/
├── controller/
│   ├── DashboardController.java          + /api/dashboard/{indicadores,evolucao,despesas-por-categoria}
│   └── MovimentacaoController.java       ~ parâmetro opcional limite
├── service/
│   ├── DashboardService.java             + indicadores, evolução, composição (regras de cálculo)
│   ├── ParticipacaoCategorias.java       + top 5 + "Outras" + percentuais pelo maior resto (classe pura)
│   ├── ResumoFinanceiroService.java        (reutilizado: resumir mês atual e anterior)
│   └── MovimentacaoService.java          ~ listar com limite
├── repository/
│   └── MovimentacaoRepository.java       ~ findAll(spec, Pageable), totaisMensaisPorTipo, despesasPorCategoria
├── dto/
│   ├── TotalMensalPorTipo.java           + projeção
│   ├── TotalPorCategoria.java            + projeção
│   ├── Tendencia.java                    + enum ALTA/BAIXA/ESTAVEL
│   ├── IndicadorResponse.java            + record
│   ├── IndicadorSaldoResponse.java       + record
│   ├── IndicadoresMesResponse.java       + record
│   ├── MesResumo.java                    + record
│   ├── EvolucaoMensalResponse.java       + record
│   ├── ParticipacaoCategoria.java        + record
│   └── DespesasPorCategoriaResponse.java + record
├── config/
│   └── RelogioConfig.java                + bean Clock (mês corrente testável — R6)
└── exception/GlobalExceptionHandler.java ~ YearMonth

backend/src/test/java/br/com/controlefinanceiro/
├── service/DashboardServiceIndicadoresTest.java      +
├── service/DashboardServiceEvolucaoTest.java         +
├── service/ParticipacaoCategoriasTest.java           +
├── service/MovimentacaoServiceConsultaTest.java      ~ + casos de limite
└── controller/
    ├── DashboardIndicadoresIT.java                   + (inclui comparação com /api/movimentacoes/resumo)
    ├── DashboardEvolucaoIT.java                      +
    ├── DashboardDespesasPorCategoriaIT.java          +
    ├── MovimentacaoUltimasIT.java                    + (limite)
    ├── DashboardConsistenciaIT.java                  + (SC-005: alterar/excluir refletem)
    └── DashboardDesempenhoIT.java                    + (5.000 movimentações)

frontend/src/
├── App.jsx                               ~ /dashboard, / → /dashboard
├── index.css                             ~ estilos do dashboard (gráficos, setas, tabelas)
├── api/
│   ├── dashboardApi.js                   + indicadores(mes), evolucao(mes), despesasPorCategoria(mes)
│   └── movimentacaoApi.js                ~ listar repassa limite
├── utils/
│   ├── formatadores.js                   ~ formatarPercentual, nomeDoMes, nomeCurtoDoMes
│   └── meses.js                          + mesCorrenteIso, mesValido, mesAnterior, mesSeguinte, periodoDoMes
├── hooks/
│   └── useBlocoDoDashboard.js            + carga independente de um bloco (dados/carregando/erro)
├── components/
│   ├── Layout.jsx                        ~ item "Dashboard"
│   ├── MovimentacaoLista.jsx             ~ prop somenteLeitura
│   ├── Mensagem.jsx                        (reutilizado)
│   └── dashboard/
│       ├── SeletorDeMes.jsx              + anterior/próximo/mês atual + selects mês/ano
│       ├── IndicadoresMes.jsx            + 3 cartões + comparação
│       ├── Variacao.jsx                  + seta/sinal/percentual/rótulo favorável
│       ├── GraficoEvolucao.jsx           + colunas SVG + tabela sempre visível com valores exatos e saldo
│       ├── DespesasPorCategoria.jsx      + barras com nome, valor e % em texto (já são a alternativa acessível) + links
│       └── UltimasMovimentacoes.jsx      + MovimentacaoLista somenteLeitura + "Ver todas"
├── pages/
│   └── DashboardPage.jsx                 + lê ?mes=, orquestra os 4 blocos
└── __tests__/
    ├── meses.test.js                     +
    ├── formatadores.test.js              ~ + percentual e nome do mês
    ├── SeletorDeMes.test.jsx             +
    ├── DashboardPage.test.jsx            +
    ├── IndicadoresMes.test.jsx           +
    ├── GraficoEvolucao.test.jsx          +
    ├── DespesasPorCategoria.test.jsx     +
    └── UltimasMovimentacoes.test.jsx     +
```

**Structure Decision**: mesma aplicação web; o dashboard é uma fatia vertical nova
(`DashboardController` → `DashboardService` → `MovimentacaoRepository`) que depende dos serviços
da 002 e não o contrário. No frontend, os componentes do dashboard ficam em
`components/dashboard/` para não misturar com os componentes de cadastro.

### Estratégia de consultas (por abertura do dashboard / troca de mês)

| Bloco | Requisição | Consultas ao banco |
|---|---|---|
| Indicadores | `GET /api/dashboard/indicadores?mes=` | 2 × `totaisNoPeriodo` (mês e anterior, via `ResumoFinanceiroService`) |
| Evolução | `GET /api/dashboard/evolucao?mes=` | 1 × `totaisMensaisPorTipo` (6 meses, group by ano/mês/tipo) |
| Composição | `GET /api/dashboard/despesas-por-categoria?mes=` | 1 × `despesasPorCategoria` (group by categoria) |
| Últimas | `GET /api/movimentacoes?dataInicio&dataFim&limite=5` | 1 seleção limitada + 1 contagem (página) |

Total: 4 requisições paralelas, 6 consultas agregadas/limitadas; nenhuma carrega o mês inteiro em
memória. Sem cache — dados sempre atuais (FR-015).

### Dependências e ordem incremental

```text
Clock, DTOs/projeções ─┐
Repo: totaisMensaisPorTipo, despesasPorCategoria, findAll(spec, Pageable) ─┐
ResumoFinanceiroService (002) ───────────────────────────────────────────┼─> DashboardService ─> DashboardController
ParticipacaoCategorias (puro) ───────────────────────────────────────────┘
MovimentacaoService.listar(limite) ─> MovimentacaoController(limite)
                                                    │ API
utils (meses, percentual) + dashboardApi ─> blocos (Indicadores, Evolução, Composição, Últimas) ─> DashboardPage ─> App/Layout
```

1. Utilitários/DTOs/Clock e consultas → 2. US1 indicadores (backend + cartões) e US2 seletor de mês
(página com URL) → 3. US3 evolução e composição → 4. US4 últimas (limite) → 5. navegação, página
inicial, desempenho, responsividade, quickstart e regressão.

## Complexity Tracking

Nenhuma violação da Constituição. Alterações em código existente justificadas na tabela acima;
limitações L1–L4 registradas em research.md.
