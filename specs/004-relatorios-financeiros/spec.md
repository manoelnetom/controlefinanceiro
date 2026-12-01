# Feature Specification: Relatórios Financeiros

**Feature Branch**: `004-relatorios-financeiros`

**Created**: 2026-12-01

**Status**: Draft

**Input**: User description: "Relatórios Financeiros — análise detalhada de receitas e despesas com
intervalo livre de datas, filtros por tipo e categoria, resumo do período (totais, saldo e
quantidades), receitas e despesas por categoria, comparação entre dois períodos, detalhamento das
movimentações e exportação em CSV e PDF, complementando o Dashboard."

## Clarifications

### Session 2026-12-01

- Q: Os filtros de tipo e categoria valem para todas as seções do relatório? → A: Sim — resumo,
  saldo, comparação, categorias, detalhamento e exportações (diferente do resumo da tela de
  Movimentações da 002, que ignora esses filtros).
- Q: O que o arquivo CSV deve conter? → A: O usuário escolhe a seção a exportar — resumo,
  por categoria ou movimentações —, gerando um arquivo CSV por seção, cada um com uma única tabela.
- Q: O PDF exportado deve incluir os gráficos ou só as tabelas? → A: Tabelas + os mesmos gráficos
  da tela (receitas e despesas por categoria e comparação entre períodos).
- Q: A seleção de período deve oferecer atalhos prontos além das datas livres? → A: Sim —
  "Este mês", "Mês anterior", "Últimos 3 meses" (os 3 meses civis terminando no atual) e
  "Este ano", além das datas livres.

**Contexto**: o Dashboard (003) trabalha sempre com um mês fechado e mostra no máximo 5 categorias
de despesa; a análise detalhada (receitas por categoria, intervalos livres, exportação) ficou
explicitamente para esta funcionalidade (Clarification Q2 da 003). A Constituição determina que
"os relatórios DEVEM considerar o período informado pelo usuário".

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Resumo do período escolhido (Priority: P1)

O usuário escolhe qualquer intervalo de datas e vê total de receitas, total de despesas, saldo e
a quantidade de receitas e de despesas registradas no período.

**Why this priority**: é a base de todo relatório e responde "quanto entrou e saiu entre estas
datas?", algo que o Dashboard (mês fechado) não oferece.

**Independent Test**: com movimentações conhecidas, consultar um intervalo que atravessa meses e
conferir os cinco indicadores.

**Acceptance Scenarios**:

1. **Given** existem receitas de R$ 5.000,00 (05/10) e R$ 800,50 (20/11) e despesas de
   R$ 1.200,00 (01/11), R$ 350,75 (10/11) e R$ 99,90 (31/12), **When** o usuário consulta de
   15/10/2026 a 30/11/2026, **Then** vê receitas R$ 800,50 (1 receita), despesas R$ 1.550,75
   (2 despesas) e saldo -R$ 750,25. *(Critérios 1, 2, 12; RN01, RN04)*
2. **Given** o usuário informa data inicial 01/12/2026 e final 01/11/2026, **When** consulta,
   **Then** a consulta é recusada com a mensagem "A data inicial deve ser anterior ou igual à
   data final." *(RN02)*
3. **Given** um período sem movimentações, **When** o usuário consulta, **Then** os totais e o
   saldo são R$ 0,00, as quantidades são 0 e a mensagem "Nenhuma movimentação no período." é
   exibida. *(Critério 11, RN06)*
4. **Given** um único dia (data inicial = data final), **When** o usuário consulta, **Then** o
   relatório considera apenas as movimentações daquele dia.
5. **Given** hoje é 15/11/2026, **When** o usuário escolhe os atalhos, **Then** os períodos
   aplicados são: "Este mês" 01/11/2026–30/11/2026; "Mês anterior" 01/10/2026–31/10/2026;
   "Últimos 3 meses" 01/09/2026–30/11/2026; "Este ano" 01/01/2026–31/12/2026.

---

### User Story 2 - Receitas e despesas por categoria (Priority: P1)

O usuário vê, para o período, as despesas e as receitas agrupadas por categoria, com valor total,
quantidade de movimentações e percentual sobre o total do respectivo tipo, em ordem decrescente
de valor, com gráficos.

**Why this priority**: é a análise que mostra "onde o dinheiro foi" e "de onde veio" — o principal
valor de um relatório além dos totais.

**Independent Test**: com movimentações em várias categorias, conferir valores, quantidades,
percentuais e ordem de cada tipo.

**Acceptance Scenarios**:

1. **Given** no período há despesas Moradia R$ 1.200,00 (1 movimentação) e Alimentação
   R$ 350,75 (2 movimentações), **When** o relatório é exibido, **Then** as despesas por
   categoria mostram Moradia R$ 1.200,00 · 1 · 77,4% e Alimentação R$ 350,75 · 2 · 22,6%, nessa
   ordem. *(Critério 3, RN05)*
2. **Given** no período há receitas Salário R$ 5.000,00 e Freelance R$ 800,50, **When** o
   relatório é exibido, **Then** as receitas por categoria mostram Salário 86,2% e Freelance
   13,8%, nessa ordem. *(Critério 4, RN05)*
3. **Given** qualquer relatório por categoria, **Then** a soma dos valores é igual ao total do
   tipo e a soma dos percentuais é 100,0%. *(Critério 12)*
4. **Given** o período tem despesas mas nenhuma receita, **When** o relatório é exibido,
   **Then** a seção de receitas mostra "Nenhuma receita no período." *(RN06)*
5. **Given** a lista de categorias, **When** o usuário escolhe uma categoria, **Then** vê o
   detalhamento das movimentações dessa categoria no período (US4).

---

### User Story 3 - Filtrar o relatório por tipo e categoria (Priority: P2)

O usuário restringe o relatório a um tipo (receitas ou despesas) e/ou a uma categoria.

**Why this priority**: refina a análise; o relatório já é útil sem filtros.

**Independent Test**: aplicar cada filtro e conferir que as seções exibidas refletem o filtro.

**Acceptance Scenarios**:

1. **Given** o filtro tipo = Despesas, **When** o relatório é exibido, **Then** os indicadores
   e as seções consideram apenas despesas e a seção de receitas por categoria não é exibida.
   *(Critério 7)*
2. **Given** o filtro categoria = Alimentação, **When** o relatório é exibido, **Then** os
   totais, quantidades e o detalhamento consideram apenas movimentações de Alimentação.
   *(Critério 7)*
3. **Given** filtros aplicados, **When** o usuário recarrega a página ou compartilha o endereço,
   **Then** o mesmo relatório (período e filtros) é exibido.
4. **Given** o filtro categoria = Alimentação, **When** o usuário compara períodos ou exporta,
   **Then** a comparação e os arquivos também consideram apenas Alimentação (os filtros valem
   para todas as seções).

---

### User Story 4 - Detalhamento das movimentações (Priority: P2)

O usuário vê, numa tabela, as movimentações que compõem o relatório (período e filtros), podendo
abrir o detalhamento a partir de uma categoria.

**Why this priority**: permite conferir os números; depende do relatório já existir.

**Independent Test**: comparar a soma das linhas da tabela com os totais exibidos.

**Acceptance Scenarios**:

1. **Given** um relatório exibido, **When** o usuário abre o detalhamento, **Then** vê data,
   descrição, categoria, tipo e valor de cada movimentação do período e dos filtros, em ordem
   cronológica decrescente, e a soma das linhas coincide com os totais. *(Critério 6)*
2. **Given** a categoria Alimentação nas despesas por categoria, **When** o usuário a escolhe,
   **Then** o detalhamento mostra apenas as movimentações de Alimentação no período. *(RF06)*
3. **Given** o período tem mais de 50 movimentações, **When** o detalhamento é exibido,
   **Then** as movimentações são apresentadas em páginas de 50, com navegação entre páginas e
   indicação do total de registros.

---

### User Story 5 - Comparar dois períodos (Priority: P2)

O usuário compara receitas, despesas e saldo de dois períodos e vê as diferenças absolutas e
percentuais.

**Why this priority**: análise avançada; depende do cálculo do resumo (US1).

**Independent Test**: comparar dois períodos com totais conhecidos e conferir cada diferença.

**Acceptance Scenarios**:

1. **Given** o período A (01/11/2026–30/11/2026) com receitas R$ 5.800,50 e despesas
   R$ 1.550,75 e o período B (01/10/2026–31/10/2026) com receitas R$ 5.000,00 e despesas
   R$ 1.240,60, **When** o usuário compara A com B, **Then** vê receitas +R$ 800,50 (+16,0%),
   despesas +R$ 310,15 (+25,0%) e saldo +R$ 490,35 (+13,0%), com gráfico comparativo.
   *(Critério 5, RN07)*
2. **Given** o período de referência (B) tem total zero em um indicador, **When** a comparação é
   exibida, **Then** a variação percentual desse indicador aparece como "sem base de
   comparação", mantendo a diferença absoluta. *(RN08)*
3. **Given** o saldo do período de referência é negativo, **When** a comparação é exibida,
   **Then** a variação percentual do saldo é calculada sobre o valor absoluto da referência e
   o sinal indica se o saldo melhorou ou piorou.
4. **Given** o usuário abre a comparação, **When** ainda não escolheu o período de referência,
   **Then** ele é sugerido como o período imediatamente anterior de mesma duração (ex.: para
   01/11–30/11, sugere 02/10–31/10), podendo ser alterado livremente.

---

### User Story 6 - Exportar o relatório (Priority: P3)

O usuário baixa o relatório exibido em CSV (para planilhas) e em PDF (para guardar ou imprimir),
com os mesmos filtros e valores da tela.

**Why this priority**: conveniência; depende de todas as seções.

**Independent Test**: exportar um relatório filtrado e conferir que os valores do arquivo são
idênticos aos da tela.

**Acceptance Scenarios**:

1. **Given** um relatório exibido com período e filtros, **When** o usuário escolhe exportar em
   CSV a seção "Resumo", "Por categoria" ou "Movimentações", **Then** recebe um arquivo CSV com
   uma única tabela daquela seção e os mesmos valores da tela (no CSV por categoria, receitas e
   despesas aparecem na mesma tabela, com uma coluna de tipo). *(Critérios 8, 10; RN10)*
2. **Given** um relatório exibido, **When** o usuário exporta em PDF, **Then** recebe um
   documento com título, período, filtros aplicados, data de geração, resumo, receitas e
   despesas por categoria (tabelas e gráficos), a comparação entre períodos (tabela e gráfico,
   quando houver período de referência) e o detalhamento das movimentações, com valores
   idênticos aos da tela. *(Critérios 9, 10)*
3. **Given** um período sem movimentações, **When** o usuário exporta, **Then** o PDF é
   gerado com valores zerados e a indicação "Nenhuma movimentação no período."; o CSV de Resumo
   traz valores zerados e quantidades 0, e os CSVs Por categoria e Movimentações trazem apenas
   a linha de cabeçalho
4. **Given** valores com centavos, **When** exportados, **Then** os valores no arquivo são
   exatos em centavos (sem arredondamento nem notação científica).

---

### Edge Cases

- Data inicial posterior à final: recusado com mensagem (RN02).
- Data ausente ou inválida: recusado indicando o campo; ao abrir a tela sem período, aplica-se o
  mês corrente.
- Intervalos longos (vários anos) e datas futuras: permitidos; relatório calculado normalmente.
- Período com só receitas ou só despesas: a seção do tipo ausente mostra mensagem própria.
- Filtro por categoria inexistente: recusado informando que a categoria não foi encontrada.
- Filtro de categoria incompatível com o filtro de tipo (ex.: tipo Receitas + categoria de
  despesa): resultado vazio com mensagem, sem erro.
- Categoria renomeada: o relatório e as exportações usam o nome atual.
- Comparação com períodos sobrepostos: permitida; cada período é calculado de forma independente.
- Comparação em que ambos os períodos têm zero: diferenças zero e "sem base de comparação".
- Muitas categorias (ex.: 30): todas listadas (sem agrupar em "Outras"), com percentuais somando
  100,0%.
- Valores muito altos (até R$ 9.999.999.999.999,99): exibidos e exportados sem perda de precisão e
  sem quebrar o layout.
- Exportação com milhares de movimentações (até 5.000): concluída dentro da meta de desempenho.
- Descrições ou nomes de categoria com vírgula, ponto e vírgula, aspas ou acentos: exportados
  corretamente no CSV e no PDF.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: O sistema DEVE permitir consultar relatórios para qualquer intervalo de datas
  (inicial e final, ambas inclusivas), sem a restrição de mês fechado do Dashboard. *(RF01)*
- **FR-002**: O sistema DEVE recusar períodos com data inicial posterior à final ou com datas
  ausentes/inválidas, informando o motivo. *(RN02)*
- **FR-003**: Ao abrir a área de Relatórios sem período informado, o período padrão DEVE ser o
  mês corrente.
- **FR-003a**: A seleção de período DEVE oferecer os atalhos "Este mês", "Mês anterior",
  "Últimos 3 meses" (os 3 meses civis terminando no mês atual) e "Este ano" (01/01 a 31/12 do
  ano atual), que apenas preenchem as datas inicial e final — editáveis em seguida.
- **FR-004**: O resumo DEVE apresentar total de receitas, total de despesas, saldo (receitas −
  despesas), quantidade de receitas e quantidade de despesas do período. *(RF02, RN04)*
- **FR-005**: Os totais e o saldo do resumo DEVEM coincidir, centavo a centavo, com o resumo
  financeiro já existente (funcionalidade 002) para o mesmo período e critérios. *(Diretriz:
  não duplicar cálculos)*
- **FR-006**: O relatório DEVE apresentar despesas e receitas agrupadas por categoria, cada uma
  com nome, valor total, quantidade de movimentações e percentual sobre o total do respectivo
  tipo, em ordem decrescente de valor (empate: nome em ordem alfabética), listando todas as
  categorias com movimentação no período. *(RF03, RF04, RN05)*
- **FR-007**: Os percentuais por categoria DEVEM ter uma casa decimal e somar exatamente 100,0%
  em cada tipo; a soma dos valores das categorias DEVE ser igual ao total do tipo.
- **FR-008**: O relatório DEVE permitir filtrar por tipo de movimentação e por categoria, além
  do período; os filtros DEVEM valer para todas as seções (resumo, saldo, quantidades,
  comparação, categorias, detalhamento) e para as exportações. Com filtro de tipo, a seção do
  outro tipo não é exibida e o saldo considera apenas as movimentações filtradas. *(RF08)*
- **FR-009**: O relatório DEVE apresentar o detalhamento das movimentações do período e dos
  filtros (data, descrição, categoria, tipo e valor), em ordem cronológica decrescente, paginado
  em 50 itens com indicação do total de registros. *(RF06)*
- **FR-010**: Escolher uma categoria nas seções por categoria DEVE exibir o detalhamento restrito
  a essa categoria no período. *(RF06)*
- **FR-011**: O sistema DEVE permitir comparar dois períodos livres (período analisado e período
  de referência), exibindo receitas, despesas e saldo de cada um, as diferenças absolutas
  (analisado − referência) e as variações percentuais. *(RF05)*
- **FR-012**: As variações percentuais da comparação DEVEM ter uma casa decimal; quando o valor
  de referência for zero, DEVEM ser apresentadas como "sem base de comparação"; para o saldo, o
  percentual é calculado sobre o valor absoluto da referência. *(RN08)*
- **FR-013**: Ambos os períodos da comparação DEVEM ser calculados pelos mesmos critérios
  (mesmos filtros e regras). *(RN07)*
- **FR-014**: O período de referência DEVE ser sugerido como o período imediatamente anterior de
  mesma duração, podendo ser alterado livremente.
- **FR-015**: O sistema DEVE permitir exportar o relatório exibido em CSV e em PDF, respeitando
  período e filtros, com valores idênticos aos da tela. O PDF contém o relatório completo; o
  CSV é gerado por seção escolhida pelo usuário — Resumo, Por categoria (receitas e despesas
  numa tabela com coluna de tipo) ou Movimentações —, cada arquivo com uma única tabela.
  *(RF07, RN10)*
- **FR-016**: Os arquivos exportados DEVEM preservar valores exatos em centavos e usar datas
  DD/MM/AAAA. O PDF DEVE informar período, filtros aplicados e data/hora de geração. Cada CSV
  (uma única tabela) DEVE trazer o período no nome do arquivo; o CSV de Resumo DEVE incluir,
  como linhas da tabela, o período, os filtros aplicados e a data/hora de geração.
- **FR-017**: O CSV DEVE abrir corretamente em planilhas configuradas em português do Brasil
  (acentos preservados, vírgula como separador decimal, campos com separadores ou aspas
  protegidos).
- **FR-018**: O PDF DEVE seguir a identidade visual da aplicação (título, cores de
  receita/despesa com rótulos), ser legível em impressão A4 e incluir, além das tabelas, os
  mesmos gráficos da tela — receitas e despesas por categoria e comparação entre períodos —,
  cada gráfico acompanhado da tabela com os valores exatos.
- **FR-019**: Períodos sem movimentações DEVEM exibir valores zerados e mensagens apropriadas em
  cada seção e nas exportações. *(RN06)*
- **FR-020**: Os relatórios DEVEM refletir sempre os dados atuais das movimentações (sem valores
  obsoletos). *(RN09)*
- **FR-021**: A área de Relatórios DEVE estar acessível pela navegação principal e refletir
  período, filtros e período de referência no endereço da página.
- **FR-022**: A interface DEVE apresentar cartões de indicadores, gráficos de receitas e de
  despesas por categoria, gráfico de comparação entre períodos, tabela de detalhamento e ações
  de exportação, com estados de carregamento, vazio e erro por seção.
- **FR-023**: Os gráficos DEVEM ter alternativa textual com os mesmos valores, e receitas,
  despesas e saldos positivos/negativos DEVEM ser distinguidos por mais de um recurso visual.
- **FR-024**: A interface DEVE ser utilizável em celular, tablet e computador, seguindo a
  identidade visual das funcionalidades anteriores; valores em `R$` e datas em DD/MM/AAAA.

### Key Entities *(include if feature involves data)*

- **Filtro do Relatório**: período (data inicial e final), tipo (opcional) e categoria
  (opcional).
- **Resumo do Período** *(calculado)*: totais de receitas e despesas, saldo e quantidades de
  receitas e de despesas.
- **Total por Categoria** *(calculado)*: categoria, tipo, valor total, quantidade e percentual
  sobre o total do tipo.
- **Comparação de Períodos** *(calculada)*: período analisado e de referência, resumos de cada um,
  diferenças absolutas e variações percentuais.
- **Arquivo Exportado**: CSV ou PDF gerado a partir de um filtro, com os mesmos dados da tela.
- Reutiliza **Movimentação** e **Categoria** (001/002); nada novo é armazenado.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: O usuário obtém o resumo de um intervalo de datas qualquer em menos de 30 segundos
  a partir da abertura da área de Relatórios.
- **SC-002**: Em 100% dos casos de teste, os totais e o saldo do relatório coincidem centavo a
  centavo com o resumo financeiro existente para o mesmo período e critérios.
- **SC-003**: Em 100% dos relatórios por categoria, a soma dos valores é igual ao total do tipo e
  os percentuais somam exatamente 100,0%.
- **SC-004**: Em 100% das exportações testadas, os valores do CSV e do PDF são idênticos aos
  exibidos na tela para o mesmo período e filtros.
- **SC-005**: Com até 5.000 movimentações, o relatório completo é exibido em até 2 segundos e cada
  exportação é gerada em até 5 segundos.
- **SC-006**: Os 12 critérios de aceitação da descrição da funcionalidade são verificados por
  testes automatizados aprovados.
- **SC-007**: As telas de relatório podem ser usadas sem rolagem horizontal da página em larguras
  a partir de 360 pixels.
- **SC-008**: Em teste com usuários, ao menos 90% abrem um CSV exportado numa planilha em
  português e encontram os valores corretos sem ajustes manuais.

## Assumptions

- Mesmo contexto das funcionalidades anteriores: usuário único, sem autenticação.
- O cálculo de totais e saldo reutiliza as regras do resumo financeiro (002); percentuais por
  categoria seguem o mesmo método do Dashboard (uma casa decimal, soma exata de 100,0%), porém
  sem agrupar em "Outras" — o relatório lista todas as categorias.
- O Dashboard (mês fechado) continua sendo a visão rápida; Relatórios é a visão detalhada com
  intervalo livre. Um link do Dashboard para Relatórios do mesmo mês é desejável.
- Na comparação, o "período de referência" é a base das variações percentuais (RN08);
  diferença = analisado − referência.
- Detalhamento paginado em 50 itens na tela; as exportações incluem todas as movimentações do
  filtro (sem paginação).
- CSV no padrão brasileiro: separador ponto e vírgula, vírgula decimal, codificação que preserve
  acentos ao abrir em planilhas, datas DD/MM/AAAA; valores sem o símbolo `R$` para permitir
  cálculos na planilha.
- PDF em A4 retrato, com tabelas e gráficos (Clarifications); os gráficos devem ser
  compreensíveis também em impressão sem cor (rótulos e legendas em texto).
- Nenhum dado novo é armazenado: relatórios e exportações são gerados sob demanda.
- Fora do escopo: orçamento mensal, metas, alertas, projeções, integrações bancárias, IA,
  agendamento ou envio automático de relatórios por e-mail, autenticação.
