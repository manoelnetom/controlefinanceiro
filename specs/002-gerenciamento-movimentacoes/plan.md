# Implementation Plan: Gerenciamento de Movimentações Financeiras

**Branch**: `002-gerenciamento-movimentacoes` | **Date**: 2026-12-01 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/002-gerenciamento-movimentacoes/spec.md`

**Note**: This template is filled in by the `/speckit-plan` command; its definition describes the execution workflow.

## Summary

Completar o módulo de movimentações sobre a base da funcionalidade 001: evoluir a entidade/tabela
`movimentacao` já existente (vínculo obrigatório com `Categoria`, FK `ON DELETE RESTRICT`), expor
CRUD REST em `/api/movimentacoes` com filtros combináveis (tipo, categoria, período) via
Specifications, e um resumo financeiro por período calculado no banco com uma consulta agregada
(`COALESCE` → zeros). Regras (categoria existente, tipo compatível, valor > 0 com 2 casas) ficam
nos serviços `MovimentacaoService` e `ResumoFinanceiroService`. No frontend, nova área
"Movimentações" (página inicial) com resumo do período, filtros na URL (mês corrente por padrão),
formulário com categorias carregadas da API de categorias e formatação `R$`/`DD/MM/AAAA`.
Conflitos entre o pedido de planejamento e o projeto existente estão registrados em
[research.md](./research.md#conflitos-e-lacunas-identificados-registro-explícito).

## Technical Context

**Language/Version**: Backend Java 21 (release 21) · Frontend **JavaScript** (ES2023, JSX) — decisão do usuário; o frontend da 001 é convertido de TypeScript (conflito C1, research R1)

**Primary Dependencies**: Spring Boot 4.1.x (webmvc, data-jpa com Specifications, validation, flyway),
driver PostgreSQL · React 19, React Router 8, Axios, Vite — **nenhuma dependência nova**;
`typescript` e `@types/*` são **removidos**

**Storage**: PostgreSQL 17; tabela `movimentacao` existente (V2) + `V3__indices_movimentacao.sql`

**Testing**: JUnit 5 + Mockito; `@SpringBootTest` + MockMvc + Testcontainers (base `IntegrationTestBase`
da 001); Vitest + React Testing Library

**Target Platform**: Servidor JVM + navegadores modernos (desktop e mobile)

**Project Type**: Aplicação web (frontend e backend independentes)

**Performance Goals**: lista filtrada e resumo em ≤ 2 s com 5.000 movimentações (SC-005)

**Constraints**: precisão decimal exata (BigDecimal/NUMERIC(15,2)); pt-BR, `R$`, `DD/MM/AAAA`;
sem paginação; sem autenticação; resumo ignora tipo/categoria (Clarification Q1)

**Scale/Scope**: usuário único; até alguns milhares de movimentações; 6 endpoints; 3 telas

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio / Regra | Verificação | Status |
|---|---|---|
| I. Simplicidade | Sem dependências novas; Specifications (parte do Spring Data JPA) e uma consulta agregada; sem camadas extras | ✅ |
| II. Orientado por especificações | Spec aprovada e clarificada (3 decisões); plano rastreia FR/RN e os 16 critérios | ✅ |
| III. Cliente-servidor em camadas | Entity/Repository/Service/Controller/DTO/Exception; regras em `MovimentacaoService` e `ResumoFinanceiroService`; DTOs records, entidades nunca expostas | ✅ |
| IV. Qualidade e testes | Unitários dos serviços e da entidade, integração de todos os endpoints (sucesso e erro), testes de frontend, regressão da 001 | ✅ |
| V. Segurança e integridade | Bean Validation + regras no serviço; FK `RESTRICT`, `CHECK (valor > 0)`, `NUMERIC(15,2)`; transações; erros padronizados com códigos HTTP definidos (R8) | ✅ |
| VI. UX e padrões brasileiros | `R$ 1.234,56`, `DD/MM/AAAA`, responsivo, distinção visual por cor **e** rótulo/sinal; resumo destaca saldo, receitas e despesas do período selecionado | ✅ |
| VII. Evolução incremental | Entrega sobre a 001 já validada; histórias P1 (registrar, consultar/filtrar, resumo) antes de P2 (alterar, excluir) | ✅ |
| Seção 5 — regras fundamentais | Descrição/valor/data/tipo obrigatórios; RECEITA/DESPESA; valor positivo; categoria obrigatória; saldo = receitas − despesas; período informado; exclusão reflete nos indicadores | ✅ |
| Seção 10 — restrições | Sem integrações bancárias, extratos, pagamentos, IA, investimentos | ✅ |

**Re-check pós-design (Phase 1)**: ✅ data-model, contratos e quickstart mantêm as regras acima.

### Alterações em código da funcionalidade 001 (justificadas — restrição "não modificar sem necessidade")

| Arquivo (001) | Alteração | Justificativa |
|---|---|---|
| `model/Movimentacao.java` | + método `alterar(...)`, `trim` da descrição | Entidade criada na 001 como estrutura mínima "a ser completada" (FR-022 da 001); RF04 |
| `repository/MovimentacaoRepository.java` | + `JpaSpecificationExecutor`, consulta agregada, busca com categoria | Filtros (FR-010) e resumo (FR-012); `existsByCategoriaId` mantido |
| `exception/GlobalExceptionHandler.java` | + erros de formato de data/valor como erro de campo; FK de inserção → `CATEGORIA_NAO_ENCONTRADA` | FR-018 (mesmo formato de erro); sem isso, inserção concorrente com exclusão de categoria seria reportada como "categoria em uso" |
| `frontend/src/App.jsx`, `components/Layout.jsx` (após conversão) | Rotas de movimentações, `/` → `/movimentacoes`, navegação | FR-021, FR-024 e Assumption "página inicial = Movimentações" |
| `frontend/src/index.css` | Estilos de resumo, filtros e valores com sinal | FR-019/FR-020 reutilizando o mesmo stylesheet |
| Todo o `frontend/` (TypeScript) | Conversão para JavaScript: `.tsx`→`.jsx`, `.ts`→`.js`, `types/` → `constants/tipoMovimentacao.js`, remoção de `tsconfig*` e dependências TypeScript, `build` = `vite build` | **Decisão explícita do usuário** ("tudo em JavaScript") — research R1; sem mudança de comportamento, validada pelos testes da 001 |
| `dto/MensagensValidacao.java` | + mensagens de movimentação (reutiliza `DESCRICAO_TAMANHO`) | FR-018; mensagens centralizadas, sem duplicação (Princípio IV) |
| `BT/IntegrationTestBase.java` (teste) | + helper `salvarMovimentacao(descricao, valor, data, categoria)` | Massa de dados dos testes de integração; helpers existentes mantidos |
| `README.md` | "TypeScript" → "JavaScript"; seção de movimentações/endpoints | Documentação coerente com a decisão R1 e com a nova API |

Nenhuma alteração em `Categoria`, `CategoriaService`, `CategoriaController`, migrações V1/V2 ou
contrato de categorias.

## Project Structure

### Documentation (this feature)

```text
specs/002-gerenciamento-movimentacoes/
├── plan.md              # Este arquivo
├── research.md          # Phase 0 (inclui tabela de conflitos C1–C6)
├── data-model.md        # Phase 1
├── quickstart.md        # Phase 1
├── contracts/
│   ├── movimentacoes-api.yaml   # OpenAPI 3.1
│   └── ui-rotas.md              # Rotas e comportamentos das telas
├── checklists/requirements.md
└── tasks.md             # Phase 2 (/speckit-tasks — ainda não criado)
```

### Source Code (repository root)

Legenda: `+` novo · `~` alterado (001) · sem marca = existente reutilizado.

```text
backend/src/main/java/br/com/controlefinanceiro/
├── model/
│   ├── TipoMovimentacao.java              (reutilizado — conflito C2)
│   ├── Categoria.java                     (reutilizado: aceita(tipo))
│   └── Movimentacao.java                ~ alterar(...), trim
├── repository/
│   ├── CategoriaRepository.java           (reutilizado: findById)
│   ├── MovimentacaoRepository.java      ~ JpaSpecificationExecutor, totaisNoPeriodo(...)
│   └── MovimentacaoSpecifications.java  + predicados opcionais (tipo, categoria, período)
├── dto/
│   ├── MovimentacaoRequest.java         + record (validações)
│   ├── MovimentacaoResponse.java        + record (categoriaId, categoriaNome)
│   ├── FiltroMovimentacoes.java         + record
│   ├── TotaisPeriodo.java               + record (projeção agregada)
│   ├── ResumoFinanceiroResponse.java    + record
│   └── MensagensValidacao.java          ~ + mensagens de movimentação
├── service/
│   ├── MovimentacaoService.java         + registrar, listar, buscar, alterar, excluir
│   └── ResumoFinanceiroService.java     + resumir(dataInicio, dataFim)
├── controller/
│   └── MovimentacaoController.java      + /api/movimentacoes (+ /resumo)
└── exception/
    ├── MovimentacaoNaoEncontradaException.java      + 404
    ├── CategoriaReferenciadaInexistenteException.java + 400 CATEGORIA_NAO_ENCONTRADA (categoria do corpo/filtro)
    ├── CategoriaIncompativelException.java          + 400
    ├── PeriodoInvalidoException.java                + 400
    └── GlobalExceptionHandler.java                ~ (ver tabela de alterações)

backend/src/main/resources/db/migration/
└── V3__indices_movimentacao.sql         +

backend/src/test/java/br/com/controlefinanceiro/
├── model/MovimentacaoTest.java                                   +
├── service/MovimentacaoService{Registro,Consulta,Alteracao,Exclusao}Test.java  +
├── service/ResumoFinanceiroServiceTest.java                      +
└── controller/Movimentacao{Registro,Consulta,Resumo,Alteracao,Exclusao,Desempenho}IT.java  +

frontend/                                 (todo em JavaScript — research R1)
├── package.json                          ~ sem typescript/@types; "build": "vite build"
├── vite.config.js                        ~ (era vite.config.ts)
├── tsconfig*.json                        − removidos
└── src/
    ├── main.jsx, App.jsx                 ~ convertidos; App: rotas /movimentacoes…, / → /movimentacoes
    ├── setupTests.js, index.css          ~ convertido / estilos de resumo, filtros, valores
    ├── constants/tipoMovimentacao.js     ~ TIPOS_MOVIMENTACAO, ROTULO_TIPO (eram types/categoria.ts)
    ├── types/                            − removido (formatos documentados nos contratos/JSDoc)
    ├── api/http.js, categoriaApi.js      ~ convertidos
    ├── api/movimentacaoApi.js            + listar, buscarPorId, criar, alterar, excluir, resumo
    ├── utils/formatadores.js             + formatarMoeda, formatarData, mesCorrente, converterValor
    ├── components/
    │   ├── Layout.jsx                    ~ convertido + navegação Movimentações | Categorias
    │   ├── Categoria*.jsx, FiltroTipo.jsx, Mensagem.jsx, ConfirmacaoDialog.jsx   ~ convertidos
    │   ├── ResumoFinanceiro.jsx          + cartões Receitas/Despesas/Saldo
    │   ├── FiltrosMovimentacao.jsx       + período, tipo, categoria, limpar, todo o período
    │   ├── MovimentacaoLista.jsx         + tabela/cartões com badge e valor com sinal
    │   └── MovimentacaoForm.jsx          + tipo → categorias dinâmicas, valor com vírgula
    ├── pages/
    │   ├── Categoria*.jsx, NaoEncontradaPage.jsx   ~ convertidos
    │   ├── MovimentacoesPage.jsx         + listagem + filtros + resumo + exclusão
    │   └── MovimentacaoFormPage.jsx      + registro / edição
    └── __tests__/
        ├── *Categoria*.test.jsx, utilitarios.js    ~ convertidos (regressão da 001)
        ├── formatadores.test.js          +
        ├── MovimentacaoForm.test.jsx     +
        ├── MovimentacaoFormPage.test.jsx +
        ├── MovimentacoesPage.test.jsx    +
        ├── ResumoFinanceiro.test.jsx     +
        └── ExclusaoMovimentacao.test.jsx +
```

Legenda adicional: `−` removido.

**Structure Decision**: mesma aplicação web da 001 (backend Spring por camadas + frontend Vite),
acrescentando os componentes de movimentação nos pacotes/pastas já existentes. Categoria inexistente
referenciada no corpo ou no filtro usa uma exceção própria (`400`), distinta da
`CategoriaNaoEncontradaException` da 001 (`404`, recurso da URL), com o mesmo `codigo` (R8).

### Dependências entre componentes e ordem incremental

```text
V3 (índice) ─┐
Movimentacao (alterar) ─┼─> MovimentacaoRepository (+Specifications, totais) ─┐
DTOs + validações ──────┘                                                     ├─> MovimentacaoService ─┐
CategoriaRepository / Categoria.aceita (001) ─────────────────────────────────┘                        ├─> MovimentacaoController
                                                     ResumoFinanceiroService (totais) ─────────────────┘        │
GlobalExceptionHandler (ajustes) ───────────────────────────────────────────────────────────────────────────────┘
                                                                                                                 │ API
conversão JS ─> movimentacaoApi + formatadores ─> ResumoFinanceiro / Filtros / Lista / Form ─> Pages ─> App <──┘
```

Ordem de entrega (alinhada às prioridades do pedido e às histórias da spec):
1. Modelo e relacionamento (V3, `Movimentacao.alterar`) → 2. Repositório (Specifications, agregado)
→ 3. DTOs/validações → 4. Serviços → 5. Controller/handler → 6. Testes do backend por história
(US1 registrar → US2 consultar/filtrar → US3 resumo → US4 alterar → US5 excluir) →
7. Conversão do frontend existente para JavaScript (testes da 001 verdes) → 8. Integração
frontend (API, formatadores) → 9. Telas → 10. Validação final (quickstart, desempenho,
responsividade, regressão da 001).

## Complexity Tracking

Nenhuma violação da Constituição a justificar. Alterações em código da 001 estão justificadas na
tabela acima; conflitos entre o pedido e o projeto existente estão em research.md (C1–C6).
