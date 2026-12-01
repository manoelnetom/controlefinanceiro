# Research: Dashboard Financeiro

**Feature**: `003-dashboard-financeiro` | **Date**: 2026-12-01

Base: Constituição v1.0.0, [spec.md](./spec.md) (Clarifications Q1 = mês fechado, Q2 = indicadores +
evolução + despesas por categoria + últimas movimentações) e o código das funcionalidades 001/002
inspecionado em 2026-12-01. Nenhum `NEEDS CLARIFICATION` permanece.

## Inventário do que já existe (inspeção do código)

| Necessidade do dashboard | Já existe? | Onde (002) | Uso no dashboard |
|---|---|---|---|
| Receitas, despesas e saldo de um período | ✅ | `ResumoFinanceiroService.resumir(dataInicio, dataFim)` → `MovimentacaoRepository.totaisNoPeriodo` (1 consulta agregada, `COALESCE` → zeros) | **Reutilizado** para o mês atual e o anterior (garante SC-002 por construção) |
| Validação de período | ✅ | `MovimentacaoService.validarPeriodo` (estático) | Desnecessário: o mês é sempre válido por construção (`YearMonth`) |
| Listagem filtrada por período, ordenada por data/id desc | ✅ | `GET /api/movimentacoes?dataInicio&dataFim` → `MovimentacaoService.listar` | **Reutilizado** para as últimas 5 (com novo parâmetro opcional `limite` — L1) |
| Link para Movimentações filtradas | ✅ | URL `/movimentacoes?categoriaId=&dataInicio=&dataFim=` (FR-023 da 002) | **Reutilizado** nos links "Ver todas" e na composição (FR-008, FR-009) |
| Totais agrupados por mês | ❌ | — | **Nova** consulta agregada |
| Despesas agrupadas por categoria | ❌ | — | **Nova** consulta agregada |
| Variação contra o mês anterior | ❌ | — | **Nova** regra no serviço do dashboard |
| Formatação R$/datas, `Mensagem`, estilos de cartões | ✅ | `utils/formatadores.js`, `components/Mensagem.jsx`, `.resumo`/`.cartao-resumo` em `index.css` | **Reutilizados** |

## Limitações encontradas na implementação anterior (registro explícito)

| # | Limitação | Impacto | Solução mais simples (compatível) |
|---|---|---|---|
| L1 | `GET /api/movimentacoes` não limita resultados; o repositório só tem `findAll(Specification, Sort)` | Para as "5 mais recentes" seria preciso trazer o mês inteiro | Parâmetro **opcional** `limite` (1–50) na listagem existente; repositório ganha `findAll(Specification, Pageable)` com o mesmo `@EntityGraph`. Sem `limite`, o comportamento atual é idêntico (R4) |
| L2 | `GlobalExceptionHandler` não reconhece `YearMonth` em parâmetros | `mes=2026-13` cairia na mensagem genérica "possui um valor inválido" | Acrescentar o caso `YearMonth` → `400 REQUISICAO_INVALIDA` "O parâmetro 'mes' deve estar no formato AAAA-MM." (R7) |
| L3 | `MovimentacaoLista` sempre exibe "Editar" | O dashboard é somente leitura (Assumption da spec) | Prop opcional `somenteLeitura` (padrão `false`) que oculta as ações; uso atual inalterado (R9) |
| L4 | `/` redireciona para `/movimentacoes` | FR-014 pede o dashboard como página inicial | Redirecionar para `/dashboard` e incluir "Dashboard" na navegação (R9) |

## R1 — API: endpoints por bloco em vez de um consolidado

- **Decision**: três endpoints novos em `/api/dashboard`, um por bloco, todos com `?mes=AAAA-MM`:
  `GET /indicadores`, `GET /evolucao`, `GET /despesas-por-categoria`. As últimas movimentações usam
  a listagem existente: `GET /api/movimentacoes?dataInicio=&dataFim=&limite=5` (L1).
- **Rationale**: FR-017 exige que a falha de um bloco não impeça os demais — com endpoints
  separados cada bloco carrega e falha de forma independente (carregamento em paralelo no
  frontend). Cada endpoint tem responsabilidade única e testes focados. O custo (4 requisições
  paralelas, ~6 consultas pequenas) atende SC-004 com folga.
- **Alternatives considered**: endpoint consolidado `/api/dashboard` (uma requisição, mas
  tudo-ou-nada, contrariando FR-017, e um DTO grande); calcular variações no frontend chamando
  `/api/movimentacoes/resumo` duas vezes (colocaria regra de negócio no cliente — Princípio III);
  endpoint novo para "últimas" (redundante com a listagem existente).

## R2 — Indicadores do mês e variação (FR-001–FR-003)

- **Decision**: `DashboardService.indicadores(YearMonth mes)` chama
  `resumoFinanceiroService.resumir(mes.atDay(1), mes.atEndOfMonth())` para o mês e para
  `mes.minusMonths(1)` e calcula:

  | Indicador | Regra |
  |---|---|
  | saldo | o do resumo (receitas − despesas, BigDecimal — já calculado pela 002) |
  | variação % de receitas | `anterior == 0` → `null` (sem base); senão `(atual − anterior) / anterior × 100`, `RoundingMode.HALF_UP`, escala 1 (calculado com `MathContext.DECIMAL64` antes do arredondamento) |
  | variação % de despesas | mesma fórmula |
  | diferença do saldo | `saldoAtual − saldoAnterior` em R$ (escala 2); sempre presente |
  | tendência | `ALTA`/`BAIXA`/`ESTAVEL` comparando atual × anterior (sinal de `compareTo`) |
  | favorável | receitas: `ALTA`; despesas: `BAIXA`; saldo: diferença > 0; `ESTAVEL` → neutro (`null`) |

  `anterior == 0` cobre também "0 → 0" (sem base). A variação percentual nunca é aplicada ao
  saldo (base negativa enganaria — edge case da spec).
- **Rationale**: reutiliza o cálculo da 002 (sem duplicação; consistência por construção);
  BigDecimal ponta a ponta.
- **Alternatives considered**: uma consulta agrupando os dois meses (economiza 1 consulta, mas
  duplicaria a lógica do resumo).

## R3 — Evolução de 6 meses (FR-006)

- **Decision**: nova consulta agregada em `MovimentacaoRepository`:
  `select new TotalMensalPorTipo(year(m.data), month(m.data), m.tipo, sum(m.valor)) from Movimentacao m
  where m.data between :inicio and :fim group by year(m.data), month(m.data), m.tipo`
  (`inicio` = 1º dia de `mes − 5`, `fim` = último dia de `mes`). O serviço monta os 6 meses em
  ordem cronológica, preenche ausentes com zero e calcula `saldo = receitas − despesas` por mês.
- **Rationale**: 1 consulta para 6 meses, sem carregar movimentações; meses vazios explícitos.
- **Alternatives considered**: 6 chamadas ao `resumir` (6 consultas; aceitável, mas desnecessário);
  `date_trunc` nativo (amarra a JPQL ao PostgreSQL sem ganho).

## R4 — Últimas movimentações via listagem existente (FR-009, L1)

- **Decision**: `GET /api/movimentacoes` aceita `limite` opcional (`@Min(1) @Max(50)`); o serviço
  usa `PageRequest.of(0, limite, ORDEM_CRONOLOGICA_DECRESCENTE)` com
  `findAll(Specification, Pageable)` anotado com `@EntityGraph(attributePaths = "categoria")`.
  O dashboard pede `dataInicio`/`dataFim` do mês e `limite=5`. `limite` inválido → `400 VALIDACAO`.
- **Rationale**: reaproveita filtros, ordenação, validações e DTO da 002; a consulta traz só 5 linhas.
- **Alternatives considered**: frontend fatiar a lista completa do mês (tráfego desnecessário);
  endpoint `/api/dashboard/ultimas-movimentacoes` (redundante).

## R5 — Despesas por categoria, "Outras" e percentuais (FR-007, SC-003)

- **Decision**:
  1. Consulta agregada: `select new TotalPorCategoria(c.id, c.nome, sum(m.valor)) from Movimentacao m
     join m.categoria c where m.tipo = DESPESA and m.data between :inicio and :fim
     group by c.id, c.nome order by sum(m.valor) desc, c.nome asc`.
  2. Se houver **mais de 5** categorias: as 5 primeiras ficam; "Outras" = soma (BigDecimal) dos
     **valores originais** das demais (`categoriaId = null`, `quantidadeAgrupada` = nº de categorias).
     Assim `Σ itens = total de despesas` exatamente.
  3. Percentuais com **uma casa decimal pelo método do maior resto**: calcula a parte exata
     `valor × 1000 / total` (em décimos de %), atribui o piso a cada item e distribui os décimos
     restantes aos maiores restos (empate: ordem da lista). Garante soma **exatamente 100,0%**
     (SC-003 com folga) e arredondamento determinístico.
  4. Total de despesas = 0 → lista vazia (o frontend mostra mensagem de mês sem despesas).
- **Rationale**: atende literalmente "calculado a partir dos valores monetários originais,
  preservando a soma exata"; arredondamento independente por item poderia somar 99,9% ou 100,1%.
- **Alternatives considered**: `HALF_UP` item a item (soma pode diferir de 100); calcular "Outras"
  como `total − Σ top5` (equivalente, mas menos explícito e frágil se o total vier de outra consulta).

## R6 — Mês como `YearMonth` (FR-004, FR-005)

- **Decision**: parâmetro `mes` em `AAAA-MM` convertido para `java.time.YearMonth` pelo Spring;
  ausente → mês corrente (`YearMonth.now()` via `Clock` injetável para testes); datas do período =
  `atDay(1)` a `atEndOfMonth()`. Meses futuros são aceitos (edge case).
- **Rationale**: o tipo garante mês válido; `Clock` torna o "mês corrente" testável.
- **Alternatives considered**: `dataInicio`/`dataFim` como na 002 (permitiria intervalos livres,
  contrariando a Clarification Q1).

## R7 — Erros (FR-017)

- **Decision**: mesmo formato Problem Details; `mes` inválido → `400 REQUISICAO_INVALIDA` (L2);
  `limite` fora de 1–50 → `400 VALIDACAO`. Nenhum código de erro novo.
- **Rationale**: consistência com 001/002.

## R8 — Gráficos sem biblioteca nova (FR-013)

- **Decision**: gráficos feitos com **SVG/CSS próprios** em componentes React:
  - evolução: colunas agrupadas (receitas × despesas) por mês com rótulo de saldo;
  - despesas por categoria: barras horizontais proporcionais com valor e percentual.
  Cada gráfico tem `role="img"` + `aria-label` resumido e uma **tabela de dados** equivalente
  (visível abaixo do gráfico em telas pequenas e acessível a leitores de tela) — FR-013.
- **Rationale**: Princípio I (sem dependência nova; a Constituição não lista biblioteca de
  gráficos); os dois gráficos são simples; tabela garante acessibilidade e testabilidade.
- **Alternatives considered**: Recharts/Chart.js (dependência extra, curva de aprendizado e menor
  controle de acessibilidade); `<canvas>` (inacessível sem trabalho extra).

## R9 — Frontend: página, estado na URL e reutilização

- **Decision**:
  - Rota `/dashboard?mes=AAAA-MM`; `/` → `/dashboard`; navegação "Dashboard | Movimentações |
    Categorias" (L4).
  - Mês lido da URL e validado no cliente (`/^\d{4}-(0[1-9]|1[0-2])$/`); inválido ou ausente →
    mês corrente sem gravar na URL; anterior/próximo/"Mês atual" e seletores de mês (12 opções
    por extenso) e ano (`<select>`, ano corrente ± 5 e o ano selecionado) atualizam `?mes=`.
  - Quatro blocos independentes, cada um com seu carregamento/erro/vazio, disparados em paralelo
    quando `mes` muda; sem cache — cada abertura e troca de mês busca dados novos (FR-015).
  - Reuso: `formatarMoeda`, `formatarData`, `valorComSinal`, `Mensagem`, estilos `.resumo`/
    `.cartao-resumo`, `MovimentacaoLista` com `somenteLeitura` (L3).
  - Novos utilitários: `formatarPercentual(25)` → `25,0%`, `nomeDoMes('2026-11')` →
    `novembro de 2026`, `mesAnterior`/`mesSeguinte`, `periodoDoMes('2026-11')` →
    `{dataInicio, dataFim}`.
- **Rationale**: mesmos padrões da 002 (estado na URL, carregamento independente).
- **Alternatives considered**: `<input type="month">` (sem suporte no Firefox desktop).

## R10 — Desempenho e consistência (SC-004, SC-005, Princípio V)

- **Decision**: por abertura do dashboard: indicadores 2 consultas, evolução 1, composição 1,
  últimas 2 (dados + contagem da página) = **6 consultas agregadas/limitadas**, em 4 requisições
  paralelas. Índice existente `(data DESC, id DESC)` atende os filtros por período. **Sem cache**
  (proibido pela orientação do planejamento e desnecessário). Teste de integração com 5.000
  movimentações exige cada endpoint ≤ 2 s.
- **Alternatives considered**: cache de indicadores (risco de valores obsoletos — FR-015).

## R11 — Testes

- **Decision**:
  - Unitários: `DashboardServiceTest` (variações, sem base, tendência/favorável, diferença de saldo,
    6 meses com zeros, ordem cronológica, virada de ano), `ParticipacaoCategoriasTest` (top 5 +
    "Outras", soma exata, maior resto, empate, total zero), teste do `limite` no
    `MovimentacaoService`.
  - Integração (Testcontainers): `DashboardIndicadoresIT` (inclui **comparação direta com
    `GET /api/movimentacoes/resumo`** para o mesmo mês — SC-002), `DashboardEvolucaoIT`,
    `DashboardDespesasPorCategoriaIT`, `MovimentacaoUltimasIT` (limite e ordem), consistência
    após alterar/excluir (SC-005), mês inválido, desempenho com 5.000.
  - Frontend: utilitários de mês/percentual, `DashboardPage` (URL, navegação, mês inválido, erro
    isolado por bloco), `IndicadoresMes`, `GraficoEvolucao`, `DespesasPorCategoria` (links, tabela
    acessível), últimas movimentações.
  - Regressão: suítes da 001 e da 002 continuam verdes.
