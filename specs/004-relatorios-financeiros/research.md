# Research: Relatórios Financeiros

**Feature**: `004-relatorios-financeiros` | **Date**: 2026-12-01

Base: Constituição v1.0.0, [spec.md](./spec.md) (4 clarificações: filtros valem para tudo, um CSV por
seção, PDF com gráficos, atalhos de período) e o código de 001–003 inspecionado em 2026-12-01.
Nenhum `NEEDS CLARIFICATION` permanece.

## Inventário do que já existe

| Necessidade | Existe? | Onde | Uso nos relatórios |
|---|---|---|---|
| Predicados de filtro (tipo, categoria, período) | ✅ | `MovimentacaoSpecifications` (002) | **Reutilizados** nas consultas agregadas (R2) e no detalhamento |
| Validação de período e de categoria referenciada | ✅ | `MovimentacaoService.validarPeriodo`, `CategoriaReferenciadaInexistenteException` (002) | **Reutilizados** |
| Totais do período sem filtros | ✅ | `ResumoFinanceiroService.resumir` (002) | **Referência de consistência** (FR-005/SC-002): mesmos valores quando não há filtro de tipo/categoria |
| Percentuais com 1 casa somando 100,0 | ✅ (privado) | `ParticipacaoCategorias.distribuirDecimos` (003) | **Extraído** para `DistribuicaoPercentual` e reutilizado (R4, L1) |
| Variação percentual (HALF_UP, 1 casa, nula sem base) | ✅ (privado) | `DashboardService.variacaoPercentual` (003) | **Extraído** para `CalculoVariacao` e reutilizado (R5, L2) |
| Listagem paginada com categoria carregada | ✅ | `MovimentacaoRepository.findAll(Specification, Pageable)` + `@EntityGraph` (003) | **Reutilizada** no detalhamento (R6) |
| Lista somente leitura, formatação, carga independente | ✅ | `MovimentacaoLista somenteLeitura`, `formatadores.js`, `useBlocoDoDashboard` (002/003) | **Reutilizados** no frontend |
| Totais **com** filtros de tipo/categoria, **quantidades**, receitas por categoria | ❌ | — | **Novas** consultas agregadas (R2) |
| Exportação CSV/PDF | ❌ | — | **Nova** (R7, R8) |

## Limitações encontadas (registro explícito)

| # | Limitação | Solução mais simples (compatível) |
|---|---|---|
| L1 | Maior resto está preso a `ParticipacaoCategorias` (top 5 + "Outras") | Extrair `DistribuicaoPercentual.emDecimos(List<BigDecimal>)`; `ParticipacaoCategorias` passa a delegar (comportamento idêntico, testes da 003 continuam verdes) |
| L2 | Variação percentual é privada do `DashboardService` e não trata base negativa (o dashboard não calcula % de saldo) | Extrair `CalculoVariacao.percentual(atual, referencia)` com base em `referencia.abs()` (para bases positivas — receitas/despesas do dashboard — o resultado é idêntico); o dashboard passa a delegar |
| L3 | `ResumoFinanceiroService` não aceita filtros de tipo/categoria nem conta movimentações | Nova consulta agregada com filtros e `count` no `RelatorioRepository` (R2); o serviço da 002 fica inalterado e serve de oráculo nos testes |
| L4 | `GET /api/movimentacoes` devolve lista simples (sem total de páginas) | Endpoint próprio do relatório para o detalhamento paginado (R6); a listagem da 002 não muda |

## R1 — API dos relatórios

- **Decision**: controller `RelatorioController` em `/api/relatorios`, todos com os mesmos
  parâmetros de filtro (`dataInicio`, `dataFim` obrigatórios; `tipo`, `categoriaId` opcionais),
  lidos como `@RequestParam` individuais (mesmo padrão do `MovimentacaoController` da 002, para que
  tipo/data mal formatados continuem gerando `TIPO_INVALIDO`/`REQUISICAO_INVALIDA` pelo handler
  existente) e reunidos pelo controller no record `FiltroRelatorio` (sem `@Valid`/`@ModelAttribute`:
  a ligação de record por `@ModelAttribute` transformaria erros de conversão em `VALIDACAO` com
  mensagem técnica em inglês):
  `GET /resumo`, `GET /categorias`, `GET /comparacao` (+ `referenciaInicio`, `referenciaFim`
  opcionais), `GET /movimentacoes` (+ `pagina`), `GET /exportacao.csv` (+ `secao`),
  `GET /exportacao.pdf` (+ referência opcional). Um endpoint por seção para carregamento e
  falha independentes na tela (mesmo padrão do dashboard).
- **Rationale**: contratos claros e testáveis por seção; exportação reaproveita exatamente os
  mesmos métodos de serviço que alimentam a tela (critério 10 por construção).
- **Alternatives considered**: endpoint único (tudo-ou-nada); exportação gerada no frontend
  (valores poderiam divergir do backend; difícil testar com JUnit).

## R2 — Consultas agregadas com filtros (FR-004–FR-008, L3)

- **Decision**: `RelatorioRepository` (fragmento customizado do Spring Data com `EntityManager` e
  Criteria API) que **reutiliza os predicados de `MovimentacaoSpecifications`**
  (`especificacao.toPredicate(root, query, cb)`) em duas consultas:
  1. `totaisPorTipo(filtro)` → `select tipo, sum(valor), count(id) … where <filtros> group by tipo`;
  2. `totaisPorCategoria(filtro)` → `select categoria.id, categoria.nome, tipo, sum(valor), count(id)
     … where <filtros> group by categoria.id, categoria.nome, tipo order by sum desc, nome asc`.
  Tipos ausentes → zero (BigDecimal) e quantidade 0.
- **Rationale**: uma consulta por seção, agregada no banco; filtros opcionais sem JPQL com
  parâmetros nulos (problema de tipagem no PostgreSQL já contornado na 002 com Specifications).
- **Alternatives considered**: JPQL com `:p is null or …` (falha de tipagem); carregar
  movimentações e somar em memória (viola "agregação no banco").

## R3 — Consistência com a 002 e "não duplicar cálculos" (FR-005, SC-002)

- **Decision**: o saldo é sempre `receitas.subtract(despesas)` sobre os totais da consulta
  agregada (mesma regra RN04 da 002). Testes de integração comparam, **sem filtros de tipo e
  categoria**, `GET /api/relatorios/resumo` com `GET /api/movimentacoes/resumo` em vários períodos.
- **Rationale**: o resumo da 002 não aceita filtros (decisão da 002), então não pode ser
  reutilizado diretamente; a consistência é garantida por teste.

## R4 — Percentuais por categoria (FR-006, FR-007, L1)

- **Decision**: `DistribuicaoPercentual.emDecimos(valores)` (maior resto em décimos de ponto
  percentual — mesmo algoritmo da 003) aplicado **separadamente** às receitas e às despesas; todas
  as categorias listadas (sem "Outras").
- **Rationale**: reaproveita o método já validado; soma exata 100,0 por tipo.

## R5 — Comparação entre períodos (FR-011–FR-014, L2)

- **Decision**: `ComparacaoService` calcula o resumo (R2) do período analisado e do de referência
  com o **mesmo** `FiltroRelatorio` (tipo/categoria), e para receitas, despesas e saldo:
  `diferenca = analisado − referencia`; `percentual = CalculoVariacao.percentual(analisado,
  referencia)` = `(analisado − referencia) / |referencia| × 100`, `HALF_UP`, 1 casa, nulo se
  `referencia == 0` ("sem base de comparação"). Referência ausente →
  `PeriodoUtil.anteriorDeMesmaDuracao(dataInicio, dataFim)` (ex.: 01/11–30/11 → 02/10–31/10);
  o backend devolve as datas usadas, que a tela exibe e grava na URL.
- **Rationale**: regra única no backend (Princípio III); dividir por `|referência|` faz o sinal
  da variação acompanhar a melhora/piora mesmo com saldo de referência negativo (cenário 3 da US5).

## R6 — Detalhamento paginado (FR-009, FR-010, L4)

- **Decision**: `GET /api/relatorios/movimentacoes?…&pagina=N` (base 0, tamanho fixo 50) usando
  `MovimentacaoRepository.findAll(Specification, Pageable)` com a ordenação da 002 (data desc, id
  desc) → `PaginaMovimentacoes(itens, pagina, tamanhoPagina, totalItens, totalPaginas)`.
  Exportações usam a versão sem paginação (`findAll(Specification, Sort)`).
- **Rationale**: reaproveita repositório, specifications, ordenação e `MovimentacaoResponse`.

## R7 — CSV por seção (FR-015–FR-017; Clarification Q2)

- **Decision**: gerado no backend por `CsvRelatorioWriter` sem biblioteca externa:
  UTF-8 **com BOM** (Excel reconhece acentos), separador `;`, quebra de linha `\r\n`, decimais com
  vírgula e 2 casas (`BigDecimal.setScale(2)` + troca do ponto — sem `double`), percentuais com 1
  casa, datas DD/MM/AAAA, campos com `;`, `"`, quebra de linha ou espaços nas pontas entre aspas
  com aspas duplicadas. Uma única tabela por arquivo:
  - `resumo`: `Indicador;Valor` (Período, Filtros, Gerado em, Total de receitas, Total de
    despesas, Saldo, Quantidade de receitas, Quantidade de despesas) — atende FR-016 para CSV;
  - `categorias`: `Tipo;Categoria;Valor;Quantidade;Percentual`;
  - `movimentacoes`: `Data;Descrição;Categoria;Tipo;Valor`.
  Coluna Tipo com os rótulos "Despesa"/"Receita" (não o valor do enum). Período vazio: CSVs de
  categorias e movimentações só com o cabeçalho; CSV de resumo com zeros (US6/AC3).
  Cabeçalho HTTP `Content-Disposition: attachment; filename="relatorio-<secao>-AAAA-MM-DD_AAAA-MM-DD.csv"`.
- **Rationale**: formato simples, sem dependência; padrão brasileiro de planilhas (SC-008).
- **Alternatives considered**: OpenCSV/Commons CSV (dependência para algo trivial); vírgula como
  separador (conflita com a vírgula decimal pt-BR).

## R8 — PDF com tabelas e gráficos (FR-015, FR-016, FR-018; Clarification Q3) — **dependência nova**

- **Decision**: **OpenPDF** (`com.github.librepdf:openpdf`, licença LGPL 2.1 / MPL 2.0, fork
  mantido do iText 4) no backend, gerado por `PdfRelatorioWriter`:
  - A4 retrato; título "Relatório financeiro", período, filtros, data/hora de geração;
  - seções: resumo (tabela), despesas e receitas por categoria (tabela + gráfico de barras
    horizontais), comparação (tabela + gráfico de colunas agrupadas, quando houver referência),
    detalhamento completo (tabela, repetindo cabeçalho a cada página);
  - **gráficos desenhados com as primitivas vetoriais do próprio OpenPDF** (retângulos e texto via
    `PdfContentByte`) — sem biblioteca de gráficos; cores de receita/despesa da aplicação +
    rótulos em texto (compreensível em impressão sem cor);
  - fonte padrão Helvetica (WinAnsi cobre os acentos do português); valores formatados em pt-BR
    a partir de BigDecimal.
- **Rationale**: gerar no backend garante que o PDF use os mesmos números do serviço (critério 10)
  e permite testar com JUnit (extração de texto com `PdfTextExtractor` do próprio OpenPDF). Os
  gráficos necessários são barras simples — desenhá-los vetorialmente evita uma segunda
  dependência (JFreeChart) e mantém o PDF nítido na impressão. **Justificativa perante a
  Constituição**: a seção 3 não prevê geração de PDF; a exigência vem da spec (RF07) e não há como
  atendê-la só com a stack atual. Escolhida a opção com menor superfície: uma única biblioteca,
  licença compatível, sem serviços externos.
- **Alternatives considered**: Apache PDFBox (Apache 2.0; ótimo, mas sem tabelas — layout manual
  muito mais extenso); JasperReports (pesado, templates XML); geração no navegador com
  jsPDF/html2canvas (PDF rasterizado, números vindos da tela, difícil testar no backend);
  JFreeChart para gráficos (dependência extra desnecessária para barras).

## R9 — Erros e validação

- **Decision**: `dataInicio`/`dataFim` como `@RequestParam` obrigatórios; ausência →
  `MissingServletRequestParameterException`, **hoje não tratada (cairia no 500 genérico)** →
  novo `@ExceptionHandler` no `GlobalExceptionHandler`: `400 VALIDACAO` com
  `erros[{campo, mensagem}]` e mensagens em português por parâmetro ("A data inicial é
  obrigatória.", "A data final é obrigatória.", "A seção é obrigatória."; demais: "O parâmetro
  '<nome>' é obrigatório."); período
  invertido → `400 PERIODO_INVALIDO`; categoria inexistente → `400 CATEGORIA_NAO_ENCONTRADA`; tipo
  ou data mal formatados → `400 TIPO_INVALIDO`/`REQUISICAO_INVALIDA` (handler existente); `secao`
  inválida → `400 REQUISICAO_INVALIDA` ("Seção inválida. Valores aceitos: resumo, categorias,
  movimentacoes."); `pagina` < 0 → `400 VALIDACAO`. Referência incompleta (só uma das datas) →
  nova `ReferenciaIncompletaException` (subclasse de `RegraNegocioException`) → `400 VALIDACAO`
  com `erros[{campo: "referenciaInicio"|"referenciaFim", mensagem: "Informe as duas datas do
  período de referência."}]` (o handler de `RegraNegocioException` passa a incluir `erros` quando
  a exceção os fornecer).
- **Rationale**: mesmo formato Problem Details de 001–003; nenhum código de erro novo além do
  necessário.

## R10 — Frontend (FR-021–FR-024)

- **Decision**: rota `/relatorios` com URL
  `?dataInicio&dataFim&tipo&categoriaId&referenciaInicio&referenciaFim&pagina`; item
  "Relatórios" na navegação e link "Ver relatório do mês" no Dashboard. Componentes em
  `components/relatorios/`: `FiltrosRelatorio` (datas + atalhos + tipo + categoria),
  `ResumoRelatorio` (5 cartões), `CategoriasRelatorio` (barras SVG/CSS + tabela; clique abre o
  detalhamento filtrado), `ComparacaoPeriodos` (datas da referência + colunas SVG + tabela com
  diferenças), `DetalhamentoRelatorio` (`MovimentacaoLista somenteLeitura` + paginação),
  `ExportacaoRelatorio` (botão PDF; CSV com seleção de seção). Downloads via Axios
  `responseType: 'blob'` + `URL.createObjectURL`, nome do arquivo do `Content-Disposition`.
  Atalhos em `utils/periodos.js` (`esteMes`, `mesAnterior`, `ultimos3Meses`, `esteAno` —
  preenchem as datas). Reuso: `useBlocoDoDashboard` (carga independente por seção), formatadores,
  `Mensagem`, estilos.
- **Rationale**: mesmos padrões da 002/003; nenhuma dependência nova no frontend.

## R11 — Desempenho (SC-005)

- **Decision**: por consulta completa: resumo 1, categorias 1, comparação 2, detalhamento 2 (página
  + contagem) = 6 consultas agregadas/limitadas; exportação PDF ≈ 5 consultas + lista completa
  (≤ 5.000 linhas). Teste de integração com 5.000 movimentações: cada endpoint de tela ≤ 2 s e cada
  exportação ≤ 5 s. Sem cache (RN09).

## R12 — Testes

- **Decision**:
  - Unitários: `DistribuicaoPercentual`, `CalculoVariacao` (inclui base negativa e zero),
    `PeriodoUtil` (mesma duração, virada de ano), `RelatorioService`, `ComparacaoService`,
    `CsvRelatorioWriter` (BOM, `;`, vírgula decimal, aspas, acentos), `PdfRelatorioWriter`
    (texto extraído contém título, período, totais e categorias).
  - Integração: um `*IT` por endpoint, filtros combinados, **consistência com
    `/api/movimentacoes/resumo`** (sem filtros), **CSV/PDF com os mesmos valores do JSON**
    (critério 10), períodos vazios, valores máximos, 5.000 movimentações.
  - Regressão: suítes de 001–003 verdes após as extrações L1/L2.
  - Frontend: atalhos de período, filtros na URL, cada seção, paginação, exportação (download
    chamado com os filtros corretos).
