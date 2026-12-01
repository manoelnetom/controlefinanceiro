# Implementation Plan: Relatórios Financeiros

**Branch**: `004-relatorios-financeiros` | **Date**: 2026-12-01 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/004-relatorios-financeiros/spec.md`

**Note**: This template is filled in by the `/speckit-plan` command; its definition describes the execution workflow.

## Summary

Relatórios somente leitura, sem novas entidades nem migrações. O backend ganha
`RelatorioController` (`/api/relatorios/resumo`, `/categorias`, `/comparacao`, `/movimentacoes`,
`/exportacao.csv`, `/exportacao.pdf`), um repositório de consultas agregadas com Criteria API que
**reutiliza os predicados `MovimentacaoSpecifications` da 002** (filtros por período, tipo e
categoria aplicados a todas as seções — Clarification Q1), e serviços `RelatorioService`,
`ComparacaoService` e escritores `CsvRelatorioWriter` (sem biblioteca) e `PdfRelatorioWriter`
(**OpenPDF**, única dependência nova, com gráficos vetoriais desenhados pela própria biblioteca).
Dois cálculos privados das funcionalidades anteriores são extraídos para reuso sem duplicação:
o maior resto (`DistribuicaoPercentual`, da 003) e a variação percentual (`CalculoVariacao`, da
003). O frontend ganha a rota `/relatorios` com filtros e atalhos de período na URL, cinco seções
independentes e exportações. Detalhes em [research.md](./research.md).

## Technical Context

**Language/Version**: Backend Java 21 · Frontend JavaScript (React 19, JSX)

**Primary Dependencies**: Spring Boot 4.1.x (webmvc, data-jpa com Criteria API, validation);
**+ OpenPDF 2.x** (`com.github.librepdf:openpdf`, LGPL 2.1/MPL 2.0) para PDF · React Router 8, Axios,
Vite — nenhuma dependência nova no frontend

**Storage**: PostgreSQL 17 — somente leitura; nenhuma tabela/migração nova

**Testing**: JUnit 5 + Mockito; MockMvc + Testcontainers; extração de texto do PDF com o próprio
OpenPDF; Vitest + React Testing Library

**Target Platform**: Servidor JVM + navegadores modernos (desktop e mobile)

**Project Type**: Aplicação web (frontend e backend independentes)

**Performance Goals**: relatório completo ≤ 2 s e cada exportação ≤ 5 s com 5.000 movimentações (SC-005)

**Constraints**: BigDecimal ponta a ponta (inclusive nos arquivos); percentuais 1 casa somando 100,0;
filtros valem para tudo; CSV pt-BR (`;`, vírgula decimal, BOM); PDF A4 com gráficos; sem cache

**Scale/Scope**: usuário único; 6 endpoints; 1 página com 5 seções e exportações

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio / Regra | Verificação | Status |
|---|---|---|
| I. Simplicidade | Sem entidades/migrações; CSV sem biblioteca; gráficos do PDF com primitivas do OpenPDF (sem JFreeChart); frontend sem dependências novas. Única adição justificada: OpenPDF (R8) | ✅ (ver Complexity Tracking) |
| II. Orientado por especificações | Spec com 4 clarificações; plano rastreia FR/SC/critérios | ✅ |
| III. Camadas | Controller (HTTP, download) → `RelatorioService`/`ComparacaoService` (regras) → `RelatorioRepository` (consultas); escritores CSV/PDF só formatam dados já calculados; nada calculado no frontend | ✅ |
| IV. Qualidade e testes | Unitários das regras e dos escritores, integração de todos os endpoints (sucesso e erro), consistência com a 002, exportação = tela, regressão 001–003; **extração L1/L2 elimina duplicação** | ✅ |
| V. Integridade | Somente leitura; BigDecimal; validação no backend; erros padronizados | ✅ |
| VI. UX e padrões brasileiros | `R$`, `DD/MM/AAAA`, CSV pt-BR, distinção por cor e rótulo, responsivo | ✅ |
| VII. Evolução incremental | Sobre 001–003 validadas; P1 (resumo, categorias) antes de P2/P3 | ✅ |
| Seção 3 — stack | Stack mantida; OpenPDF é **adição** necessária para RF07 (PDF), não substituição — ver Complexity Tracking | ✅ justificado |
| Seção 5 — "Os relatórios DEVEM considerar o período informado" | Período obrigatório em todos os endpoints | ✅ |

**Re-check pós-design (Phase 1)**: ✅

### Alterações em código existente (justificadas)

| Arquivo | Alteração | Justificativa |
|---|---|---|
| `service/ParticipacaoCategorias.java` (003) | delega o maior resto a `DistribuicaoPercentual` | L1 — não duplicar o cálculo; comportamento idêntico (testes da 003) |
| `service/DashboardService.java` (003) | delega a variação a `CalculoVariacao` | L2 — mesma regra para dashboard e comparação; bases positivas → resultado idêntico |
| `frontend/src/components/Layout.jsx` | item "Relatórios" | FR-021 |
| `frontend/src/App.jsx` | rota `/relatorios` | FR-021 |
| `frontend/src/pages/DashboardPage.jsx` | link "Ver relatório do mês" | Assumption da spec |
| `frontend/src/index.css` | estilos dos relatórios | FR-022–FR-024 |
| `backend/pom.xml` | + `openpdf` | R8 |
| `exception/GlobalExceptionHandler.java` (001) | + handler de `MissingServletRequestParameterException` (400 `VALIDACAO` com `erros[]`); `RegraNegocioException` passa a repassar `erros` opcionais | R9 — hoje parâmetro obrigatório ausente cairia no 500 genérico; nenhuma API anterior tem parâmetro obrigatório, então nada muda para elas |
| `README.md` | seção "API de relatórios" | documentação |
| `config/CorsConfig.java` (001) | expõe o cabeçalho `Content-Disposition` | o frontend lê o nome do arquivo exportado |
| `frontend/src/pages/DashboardPage.jsx` (003) | `Bloco` extraído para `components/Bloco.jsx` | reutilizado pela página de relatórios, sem duplicar |

`MovimentacaoSpecifications`, `MovimentacaoRepository`, `ResumoFinanceiroService`, entidades,
migrações e contratos anteriores **não mudam**.

## Project Structure

### Documentation (this feature)

```text
specs/004-relatorios-financeiros/
├── plan.md · research.md · data-model.md · quickstart.md
├── contracts/relatorios-api.yaml · contracts/ui-rotas.md
├── checklists/requirements.md
└── tasks.md   (/speckit-tasks)
```

### Source Code (repository root)

```text
backend/pom.xml                                   ~ + com.github.librepdf:openpdf
backend/src/main/java/br/com/controlefinanceiro/
├── controller/RelatorioController.java          + 6 endpoints (@RequestParam individuais → FiltroRelatorio); downloads com Content-Disposition
├── exception/ReferenciaIncompletaException.java  + 400 VALIDACAO com campo
├── exception/GlobalExceptionHandler.java         ~ parâmetro obrigatório ausente; erros[] em RegraNegocioException
├── service/
│   ├── RelatorioService.java                    + resumo, categorias, página de movimentações, dados p/ exportação
│   ├── ComparacaoService.java                   + dois resumos + diferenças
│   ├── ExportacaoService.java                   + reúne os dados pelos mesmos métodos da tela e chama os escritores (evita dependência circular Relatorio ↔ Comparacao)
│   ├── DistribuicaoPercentual.java              + maior resto (extraído da 003)
│   ├── CalculoVariacao.java                     + variação % sobre |referência| (extraída da 003)
│   ├── PeriodoUtil.java                         + período anterior de mesma duração
│   ├── ParticipacaoCategorias.java              ~ delega a DistribuicaoPercentual
│   └── DashboardService.java                    ~ delega a CalculoVariacao
├── repository/
│   ├── RelatorioRepository.java                 + interface (totaisPorTipo, totaisPorCategoria)
│   └── RelatorioRepositoryImpl.java             + Criteria API reutilizando MovimentacaoSpecifications
├── exportacao/
│   ├── CsvRelatorioWriter.java                  + CSV pt-BR por seção
│   ├── PdfRelatorioWriter.java                  + PDF A4 (tabelas + gráficos vetoriais)
│   ├── FormatoBrasileiro.java                   + moeda, número, percentual e data pt-BR a partir de BigDecimal/LocalDate
│   └── DadosRelatorio.java                      + record com os dados já calculados entregues aos escritores
└── dto/
    ├── FiltroRelatorio.java · SecaoCsv.java      +
    ├── TotalPorTipo.java · TotalCategoriaTipo.java   + projeções
    ├── ResumoRelatorioResponse.java · CategoriaRelatorio.java · CategoriasRelatorioResponse.java +
    └── Diferenca.java · ComparacaoPeriodosResponse.java · PaginaMovimentacoes.java +

backend/src/test/java/br/com/controlefinanceiro/
├── service/{DistribuicaoPercentual,CalculoVariacao,PeriodoUtil,RelatorioService,ComparacaoService}Test.java +
├── exportacao/{CsvRelatorioWriter,PdfRelatorioWriter,FormatoBrasileiro}Test.java +
└── controller/Relatorio{Resumo,Categorias,Comparacao,Movimentacoes,Exportacao,Desempenho}IT.java +

frontend/src/
├── App.jsx · components/Layout.jsx · pages/DashboardPage.jsx · index.css     ~
├── components/Bloco.jsx                     + bloco com carregamento/erro próprios, extraído da DashboardPage (003) e reutilizado
├── api/relatorioApi.js                      + resumo, categorias, comparacao, movimentacoes, exportar(csv|pdf)
├── utils/periodos.js                        + esteMes, mesAnterior, ultimos3Meses, esteAno
├── utils/download.js                        + salvar blob com nome do Content-Disposition
├── components/relatorios/
│   ├── FiltrosRelatorio.jsx · AtalhosPeriodo.jsx · ExportacaoRelatorio.jsx      +
│   ├── ResumoRelatorio.jsx · CategoriasRelatorio.jsx                             +
│   └── ComparacaoPeriodos.jsx · DetalhamentoRelatorio.jsx                        +
├── pages/RelatoriosPage.jsx                 + lê filtros da URL, orquestra as seções
└── __tests__/{periodos.test.js, RelatoriosPage, FiltrosRelatorio, CategoriasRelatorio,
               ComparacaoPeriodos, DetalhamentoRelatorio, ExportacaoRelatorio}.test.jsx +
```

**Structure Decision**: fatia vertical nova (`RelatorioController` → serviços → `RelatorioRepository`)
dependendo de 002/003 e não o contrário; exportação em pacote próprio (`exportacao`) por ser
formatação de saída, sem regras de negócio.

### Estratégia de consultas

| Seção | Consultas |
|---|---|
| Resumo | 1 (`totaisPorTipo`, group by tipo, sum + count, filtros) |
| Categorias | 1 (`totaisPorCategoria`, group by categoria + tipo) |
| Comparação | 2 (`totaisPorTipo` para cada período) |
| Detalhamento | 2 (página + contagem) |
| CSV | 1 (seção escolhida; movimentações sem paginação) |
| PDF | ≈ 5 (resumo, categorias, comparação, lista completa) |

### Dependências e ordem incremental

```text
DistribuicaoPercentual, CalculoVariacao, PeriodoUtil (extrações + testes, regressão 003)
  → RelatorioRepository (Criteria + Specifications 002)
  → RelatorioService (resumo, categorias, página) → ComparacaoService
  → RelatorioController (JSON) → FormatoBrasileiro → CsvRelatorioWriter → PdfRelatorioWriter (OpenPDF)
  → frontend: periodos/api → seções → RelatoriosPage → navegação/link do dashboard
```

Ordem por história: US1 resumo → US2 categorias → US3 filtros (já embutidos, testes dedicados)
→ US4 detalhamento → US5 comparação → US6 exportações.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| Dependência nova no backend (OpenPDF) fora da stack listada na Constituição (seção 3) | RF07 exige PDF com tabelas e gráficos (Clarification Q3); a stack atual não gera PDF | PDFBox: sem tabelas, layout manual extenso; gerar no navegador: PDF rasterizado, números fora do backend e sem teste JUnit; JasperReports: pesado. OpenPDF é uma única biblioteca, licença compatível, sem serviço externo |
