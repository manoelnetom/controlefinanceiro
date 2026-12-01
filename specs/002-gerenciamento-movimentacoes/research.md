# Research: Gerenciamento de Movimentações Financeiras

**Feature**: `002-gerenciamento-movimentacoes` | **Date**: 2026-12-01

Base: Constituição v1.0.0, [spec.md](./spec.md) (incluindo Clarifications de 2026-12-01) e as
decisões da funcionalidade 001 ([research 001](../001-gerenciamento-categorias/research.md)).
Nenhum item `NEEDS CLARIFICATION` permanece no Technical Context.

## Conflitos e lacunas identificados (registro explícito)

| # | Conflito / lacuna | Fontes em tensão | Resolução adotada | Requer confirmação? |
|---|---|---|---|---|
| C1 | Linguagem do frontend | Pedido do plano: "React com **JavaScript**" × implementação 001 em **TypeScript** (Constituição permite "JavaScript ou TypeScript") | **Decidido pelo usuário (2026-12-01): todo o frontend em JavaScript**, incluindo a conversão das telas da 001 (R1) | Resolvido |
| C2 | Nome do enum de tipo | Pedido do plano: `MovimentacaoTipo` × enum existente `TipoMovimentacao` (usado por `Categoria` e `Movimentacao` na 001) | Reutilizar `TipoMovimentacao` (R2) | Não — criar um segundo enum duplicaria o conceito; renomear alteraria a 001 sem ganho funcional |
| C3 | Entidade `Movimentacao` já existe | Pedido do plano: "planejar a entidade" × entidade/tabela mínima criadas na 001 (FR-022 da 001) | Evoluir a entidade e a tabela existentes, sem recriá-las (R3) | Não |
| C4 | Código HTTP para categoria inexistente informada no corpo/filtro | Spec exige recusa "informando que a categoria não foi encontrada", sem fixar código; na 001, `CATEGORIA_NAO_ENCONTRADA` é `404` para o recurso da URL | `400` com `codigo=CATEGORIA_NAO_ENCONTRADA` quando a categoria é referenciada em corpo/filtro (R8) | Não |
| C5 | Limite de valor e casas decimais | Spec (edge cases/FR-003) × coluna existente `NUMERIC(15,2)` | Coincidem: até 13 dígitos inteiros e 2 decimais (R4) | Não |
| C6 | "Testes de integração da API REST" × Testcontainers | Pedido do plano não cita a ferramenta; a 001 usa Testcontainers | Reutilizar a infraestrutura da 001 (R12) | Não |

## R1 — Linguagem do frontend (C1) — decisão do usuário

- **Decision**: **todo o frontend em JavaScript** (`.js` / `.jsx`), por decisão explícita do
  usuário em 2026-12-01. Os novos arquivos de movimentações nascem em JavaScript e os arquivos da
  001 são convertidos **antes** de iniciar as telas de movimentações:
  - `.tsx` → `.jsx` e `.ts` → `.js` (componentes, páginas, API, testes, `main`, `App`,
    `setupTests`, `vite.config`), removendo anotações de tipo sem alterar comportamento;
  - `src/types/categoria.ts` → constantes em `src/constants/tipoMovimentacao.js`
    (`TIPOS_MOVIMENTACAO`, `ROTULO_TIPO`); `src/types/problema.ts` removido (formato documentado
    nos contratos); formatos de dados documentados com comentários JSDoc onde ajudarem a leitura;
  - remover `typescript`, `@types/*`, `tsconfig*.json`; script `build` passa a `vite build`;
  - critério de aceite da conversão: os 21 testes de frontend da 001 continuam passando, o build e
    o lint (oxlint) ficam limpos e as telas de categorias se comportam igual (regressão).
- **Rationale**: atende ao pedido do usuário e à Constituição ("JavaScript ou TypeScript"), e
  mantém uma única linguagem no frontend (Princípio IV — consistência, sem duplicação). A perda
  da verificação de tipos é compensada pelos testes automatizados existentes e novos e pelos
  contratos da API.
- **Alternatives considered**: manter TypeScript (recomendação inicial, recusada pelo usuário);
  JavaScript só nos arquivos novos (duas linguagens no mesmo app); PropTypes para validar props
  (dependência nova sem necessidade).
- **Impacto na 001**: os artefatos da 001 (`plan.md`, `tasks.md`) descrevem a implementação
  original em TypeScript e são mantidos como histórico; a conversão é registrada nas tarefas da 002.

## R2 — Enum de tipo (C2)

- **Decision**: reutilizar `br.com.controlefinanceiro.model.TipoMovimentacao { RECEITA, DESPESA }`.
- **Rationale**: categoria e movimentação compartilham o mesmo vocabulário (Constituição, seção 5),
  e a regra RN05/RN06 compara os dois tipos diretamente (`Categoria.aceita(TipoMovimentacao)`, já
  implementado e testado na 001).
- **Alternatives considered**: novo enum `MovimentacaoTipo` (duplicação e conversões); renomear
  o existente (altera a 001 e o contrato de categorias sem necessidade).

## R3 — Evolução da entidade e da tabela `movimentacao` (C3)

- **Decision**: manter a tabela criada em `V2__cria_tabela_movimentacao.sql` (colunas `descricao
  VARCHAR(255)`, `valor NUMERIC(15,2) CHECK (valor > 0)`, `data DATE`, `tipo`, `categoria_id` com
  FK `fk_movimentacao_categoria ON DELETE RESTRICT`) e acrescentar `V3__indices_movimentacao.sql`
  com índice `(data DESC, id DESC)` para a ordenação/filtro por período. A entidade
  `Movimentacao` ganha método de negócio `alterar(...)`; o construtor existente é mantido.
- **Rationale**: as colunas e restrições já atendem ao modelo pedido; migrações existentes não
  são editadas (Flyway); dados já gravados são preservados (Assumption da spec).
- **Alternatives considered**: recriar a tabela (perde dados e quebra o histórico Flyway);
  chave estrangeira composta `(categoria_id, tipo) → categoria(id, tipo)` para garantir RN05/RN06
  no banco — rejeitada por exigir alterar a tabela `categoria` e duplicar no banco uma regra que o
  serviço já garante, sendo o tipo da categoria imutável (FR-012 da 001).

## R4 — Representação monetária e validação de valor (RN02, RN08, FR-003, FR-013)

- **Decision**: `BigDecimal` em todas as camadas Java; `@NotNull`, `@Positive` e
  `@Digits(integer = 13, fraction = 2)` no DTO de entrada; coluna `NUMERIC(15,2)` existente. Na
  API, o valor trafega como número JSON (ex.: `350.75`), lido pelo Jackson diretamente para
  `BigDecimal` a partir do texto (sem passar por `double`).
- **Rationale**: precisão exata em centavos; `@Digits` recusa mais de 2 casas sem arredondar
  (edge case da spec) e o máximo coincide com o armazenamento.
- **Alternatives considered**: centavos em `long` (menos legível para fins didáticos); valor como
  string no JSON (exigiria conversões manuais no frontend e no backend).

## R5 — Filtros combináveis da listagem (FR-010)

- **Decision**: `MovimentacaoRepository extends JpaSpecificationExecutor<Movimentacao>` e uma
  classe `MovimentacaoSpecifications` com predicados opcionais (`doTipo`, `daCategoria`,
  `aPartirDe`, `ate`), combinados no serviço; ordenação `Sort.by(DESC "data", DESC "id")`; a
  categoria é carregada junto (`fetch join`/`@EntityGraph`) para evitar N+1 ao exibir o nome.
- **Rationale**: Specifications fazem parte do Spring Data JPA (nenhuma tecnologia nova) e evitam
  JPQL com parâmetros nulos (`:p is null or ...`), que no PostgreSQL falha ao inferir o tipo do
  parâmetro de data.
- **Alternatives considered**: um método derivado por combinação de filtros (8 métodos); JPQL com
  parâmetros opcionais (problema de tipagem citado); Querydsl (dependência nova).

## R6 — Resumo financeiro agregado no banco (FR-012, RN09, RN10)

- **Decision**: consulta JPQL agregada única no `MovimentacaoRepository`:
  `SELECT COALESCE(SUM(CASE WHEN m.tipo = RECEITA THEN m.valor END), 0),
  COALESCE(SUM(CASE WHEN m.tipo = DESPESA THEN m.valor END), 0)
  FROM Movimentacao m WHERE m.data BETWEEN :inicio AND :fim`, projetada em um record
  `TotaisPeriodo(BigDecimal receitas, BigDecimal despesas)`. O serviço substitui limites ausentes
  por datas-sentinela (`0001-01-01` e `9999-12-31`, intervalo válido no PostgreSQL), valida
  `inicio <= fim` e calcula `saldo = receitas.subtract(despesas)`. O resumo ignora tipo/categoria
  (Clarification Q1).
- **Rationale**: uma ida ao banco, sem carregar movimentações em memória; `COALESCE` garante zeros
  (não nulos) em períodos vazios; sentinelas mantêm uma única consulta tipada.
- **Alternatives considered**: somar em memória (carrega tudo); duas consultas (uma por tipo);
  Criteria API dinâmica (mais código para o mesmo resultado).

## R7 — Validação de regras de negócio no serviço (Princípio III)

- **Decision**: `MovimentacaoService` (registro/alteração/exclusão/consulta) e
  `ResumoFinanceiroService` (consolidação). Ordem de validação no registro e na alteração:
  Bean Validation (formato) → categoria existe (`CategoriaRepository.findById`) → `categoria.aceita(tipo)`
  → persistência. Na alteração, todas as verificações ocorrem antes de modificar a entidade (sem
  alterações parciais, como na 001).
- **Rationale**: regras concentradas em serviços; o resumo fica num serviço próprio para ser
  reutilizado pelo futuro dashboard (seção 8 da spec).
- **Alternatives considered**: validar compatibilidade de tipo com anotação customizada no DTO
  (exigiria acesso ao banco dentro do validador e espalharia a regra).

## R8 — Erros, códigos HTTP e reaproveitamento do handler da 001 (FR-017, FR-018)

- **Decision**: mesmo formato Problem Details da 001 (`codigo`, `erros[]`). Novos códigos:

  | Situação | HTTP | `codigo` |
  |---|---|---|
  | Movimentação inexistente na URL | 404 | `MOVIMENTACAO_NAO_ENCONTRADA` |
  | Categoria inexistente no corpo ou no filtro | 400 | `CATEGORIA_NAO_ENCONTRADA` |
  | Tipo da movimentação ≠ tipo da categoria | 400 | `CATEGORIA_INCOMPATIVEL` |
  | Data inicial > data final | 400 | `PERIODO_INVALIDO` |
  | Campos ausentes/valor ≤ 0/casas decimais/tamanho | 400 | `VALIDACAO` (+ `erros[]`) |
  | Data ou valor com formato inválido no corpo | 400 | `VALIDACAO` (erro no campo correspondente) |
  | Data inválida em parâmetro de consulta | 400 | `REQUISICAO_INVALIDA` |
  | Tipo inválido (corpo ou filtro) | 400 | `TIPO_INVALIDO` (já existente) |

  Sucesso: `201` + `Location` (POST), `200` (GET/PUT), `204` (DELETE).
  Ajustes no `GlobalExceptionHandler` da 001 (justificados pela FR-018 — mesmo formato de erro):
  (a) formato inválido de `LocalDate`/`BigDecimal` no corpo vira erro de campo `VALIDACAO`;
  (b) violação da FK `fk_movimentacao_categoria` por **inserção/alteração** (categoria removida
  em paralelo; mensagem do PostgreSQL "is not present in table") vira `400
  CATEGORIA_NAO_ENCONTRADA`, mantendo `409 CATEGORIA_EM_USO` para a remoção de categoria
  referenciada ("is still referenced").
- **Rationale**: consistência com a 001; `404` reservado ao recurso da URL, evitando confundir
  "endpoint inexistente" com "categoria informada inexistente".
- **Alternatives considered**: `404` para categoria do corpo (ambíguo); `422` (rejeitado na 001).

## R9 — Datas (FR-007, FR-019, Clarification Q3)

- **Decision**: `LocalDate` no backend, ISO `AAAA-MM-DD` na API (corpo e parâmetros
  `dataInicio`/`dataFim`); exibição em `DD/MM/AAAA` no frontend via `Intl.DateTimeFormat('pt-BR',
  { timeZone: 'UTC' })` sobre a data ISO (evita deslocamento de fuso). Datas passadas e futuras
  aceitas; nenhuma validação de "data máxima".
- **Rationale**: dia de calendário sem fuso (Assumption da spec).
- **Alternatives considered**: `dd/MM/yyyy` na API (não padrão; acoplaria a API à apresentação).

## R10 — Frontend: telas, formatação e estado na URL (FR-019 a FR-025)

- **Decision**:
  - Rotas `/movimentacoes`, `/movimentacoes/nova`, `/movimentacoes/:id/editar`; `/` passa a
    redirecionar para `/movimentacoes`; `Layout` ganha navegação "Movimentações | Categorias".
  - Filtros na URL (`?tipo=&categoriaId=&dataInicio=&dataFim=`); sem parâmetros na URL, aplica o
    mês corrente (Clarification Q2); botão "Todo o período" limpa as datas (`?periodo=todos`
    marca a escolha explícita para não reaplicar o mês corrente).
  - `utils/formatadores.ts`: `formatarMoeda` (`Intl.NumberFormat('pt-BR', {style:'currency',
    currency:'BRL'})`), `formatarData`, `mesCorrente()`, `converterValor("1.234,56") → 1234.56`.
  - Valor digitado em campo de texto com `inputMode="decimal"` aceitando vírgula; data com
    `<input type="date">`.
  - Formulário carrega categorias pela API existente (`categoriaApi.listar(tipo)`) sempre que o
    tipo muda; limpa a categoria incompatível (FR-022); sem categorias do tipo, mostra aviso com
    link para `/categorias/nova`.
  - Distinção visual: badge Receita/Despesa (cor + rótulo) e sinal `+`/`−` no valor; saldo
    negativo com cor e sinal (FR-020).
  - Reuso: `Mensagem`, `ConfirmacaoDialog`, `extrairProblema`, estilos de badge/lista/formulário.
- **Rationale**: mesmos padrões da 001; formatação nativa do navegador, sem biblioteca extra.
- **Alternatives considered**: biblioteca de datas/máscaras (dependência desnecessária); máscara
  de moeda automática (mais complexa e pouco acessível).

## R11 — Desempenho (SC-005)

- **Decision**: índice `(data DESC, id DESC)`, índice já existente em `categoria_id`, carga da
  categoria na mesma consulta e resumo agregado; teste de integração com 5.000 movimentações
  exigindo lista filtrada e resumo em ≤ 2 s cada.
- **Rationale**: volume de uso pessoal sem paginação (Assumption da spec).
- **Alternatives considered**: paginação (fora do escopo definido).

## R12 — Estratégia de testes (Princípio IV, SC-006)

- **Decision**:
  - Unitários (JUnit 5 + Mockito): `MovimentacaoService` (registro, consulta, alteração,
    exclusão — um arquivo por história), `ResumoFinanceiroService` (saldo, limites, zeros,
    período inválido), `Movimentacao` (entidade), formatadores do frontend.
  - Integração (MockMvc + Testcontainers PostgreSQL, base `IntegrationTestBase` da 001): um `*IT`
    por história cobrindo os 16 critérios, filtros combinados, resumo com valores fracionários
    (`0,10 + 0,20 = 0,30`), reflexo de alteração/exclusão no resumo, desempenho com 5.000 registros.
  - Frontend (Vitest + React Testing Library): formulário, listagem com filtros/URL, resumo,
    exclusão.
  - Regressão da 001: suíte existente continua passando (inclusive exclusão de categoria em uso).
- **Rationale**: mesma pirâmide e ferramentas da 001.
- **Alternatives considered**: H2 (diverge do PostgreSQL — rejeitado na 001).
