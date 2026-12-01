# Feature Specification: Dashboard Financeiro

**Feature Branch**: `003-dashboard-financeiro`

**Created**: 2026-12-01

**Status**: Draft

**Input**: User description: "dashboard financeiro"

## Clarifications

### Session 2026-12-01

- Q: O período do dashboard é sempre um mês fechado ou também um intervalo livre de datas?
  → A: Sempre mês fechado (anterior/próximo, escolher mês e ano, voltar ao mês atual).
- Q: Quais blocos entram no dashboard além dos indicadores do mês? → A: Evolução dos últimos 6
  meses, despesas por categoria e últimas movimentações; análises detalhadas (receitas por
  categoria, exportação, períodos longos) ficam para a futura funcionalidade de relatórios.

**Contexto**: a Constituição define que "o dashboard DEVE destacar saldo, receitas e despesas do
período selecionado" e que o sistema deve permitir "consultar indicadores financeiros mensais".
A funcionalidade 002 deixou o dashboard gráfico fora do escopo e preparou o resumo financeiro
por período para ser reutilizado aqui.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Ver os indicadores do mês num relance (Priority: P1)

Ao abrir o dashboard, o usuário vê de imediato o total de receitas, o total de despesas e o saldo
do mês selecionado (o mês corrente por padrão), com a variação em relação ao mês anterior.

**Why this priority**: é a obrigação explícita da Constituição para o dashboard e responde à
pergunta principal do usuário ("como está meu mês?").

**Independent Test**: com movimentações em outubro e novembro, abrir o dashboard em novembro e
conferir os três totais e as variações calculadas manualmente.

**Acceptance Scenarios**:

1. **Given** hoje é 15/11/2026 e em novembro há receitas de R$ 5.800,50 e despesas de
   R$ 1.550,75, **When** o usuário abre o dashboard, **Then** são exibidos o período
   "novembro de 2026", Receitas R$ 5.800,50, Despesas R$ 1.550,75 e Saldo R$ 4.249,75.
2. **Given** em outubro as despesas foram R$ 1.240,60 e em novembro R$ 1.550,75, **When** o
   dashboard de novembro é exibido, **Then** o indicador de despesas mostra aumento de 25,0% em
   relação a outubro, sinalizado como desfavorável.
3. **Given** o mês anterior não teve despesas, **When** o dashboard é exibido, **Then** a
   variação de despesas aparece como "sem base de comparação", e não como um percentual.
4. **Given** o saldo do mês é negativo, **When** o dashboard é exibido, **Then** o saldo aparece
   como `-R$ …` com destaque de saldo negativo (cor e texto).
5. **Given** o mês selecionado não tem movimentações, **When** o dashboard é exibido, **Then**
   os três indicadores mostram R$ 0,00 e uma mensagem convida a registrar a primeira
   movimentação, com link para o cadastro.

---

### User Story 2 - Escolher o mês analisado (Priority: P1)

O usuário navega entre meses (anterior/próximo) ou escolhe um mês e ano, e todo o dashboard é
atualizado para o período escolhido.

**Why this priority**: sem trocar o período, o dashboard só mostra o mês corrente; analisar meses
anteriores é parte do objetivo "acompanhar gastos ao longo do tempo".

**Independent Test**: navegar para o mês anterior e para um mês escolhido diretamente e verificar
que todos os blocos do dashboard mudam de período.

**Acceptance Scenarios**:

1. **Given** o dashboard mostra novembro de 2026, **When** o usuário clica em "Mês anterior",
   **Then** todos os indicadores e blocos passam a refletir outubro de 2026.
2. **Given** o dashboard está aberto, **When** o usuário seleciona março de 2026, **Then** o dashboard exibe março
   de 2026 e o endereço da página reflete o mês escolhido (recarregar a página mantém o mês).
3. **Given** o dashboard mostra um mês, **When** o usuário clica em "Mês atual", **Then** volta
   ao mês corrente.
4. **Given** o dashboard, **When** o usuário procura escolher um intervalo livre de datas,
   **Then** essa opção não existe: o período é sempre um mês civil (intervalos livres continuam
   disponíveis na tela de Movimentações).

---

### User Story 3 - Acompanhar a evolução e a composição dos gastos (Priority: P2)

O usuário visualiza a evolução mensal de receitas, despesas e saldo dos últimos meses e a
distribuição das despesas do mês por categoria.

**Why this priority**: agrega análise visual ao dashboard, mas o valor central (US1/US2) existe
sem ela.

**Independent Test**: com movimentações em vários meses e categorias, conferir os valores de cada
mês na evolução e os totais e percentuais por categoria.

**Acceptance Scenarios**:

1. **Given** há movimentações de junho a novembro de 2026, **When** o dashboard de novembro é
   exibido, **Then** a evolução mostra os 6 meses (junho a novembro) com receitas, despesas e
   saldo de cada mês, inclusive meses sem movimentações com valor zero.
2. **Given** em novembro as despesas foram Alimentação R$ 350,75 e Moradia R$ 1.200,00,
   **When** o dashboard de novembro é exibido, **Then** a composição de despesas mostra Moradia
   R$ 1.200,00 (77,4%) e Alimentação R$ 350,75 (22,6%), em ordem decrescente de valor.
3. **Given** a composição de despesas é exibida, **When** o usuário escolhe uma categoria,
   **Then** é levado à listagem de movimentações filtrada por essa categoria e pelo mês.

---

### User Story 4 - Ver as últimas movimentações (Priority: P3)

O usuário vê as 5 movimentações mais recentes do mês selecionado e pode ir para a listagem
completa.

**Why this priority**: conveniência; a listagem completa já existe na funcionalidade 002.

**Independent Test**: com mais de 5 movimentações no mês, verificar que aparecem as 5 mais
recentes e que o link abre a listagem filtrada pelo mês.

**Acceptance Scenarios**:

1. **Given** o mês tem 8 movimentações, **When** o dashboard é exibido, **Then** aparecem as 5
   mais recentes (mesma ordem da listagem) e o link "Ver todas" abre `Movimentações` com o
   período do mês aplicado.

---

### Edge Cases

- Mês sem nenhuma movimentação: indicadores zerados, evolução e composição vazias com mensagem
  amigável, sem erros.
- Variação percentual quando o mês anterior tem valor zero: exibir "sem base de comparação".
- Variação de saldo quando o saldo anterior é negativo ou zero: exibir a diferença em reais em vez
  de percentual (percentual sobre base negativa é enganoso).
- Mês futuro selecionado: permitido; mostra apenas lançamentos futuros já registrados (datas
  futuras são aceitas na 002).
- Muitas categorias de despesa no mês: a composição mostra as 5 maiores e agrupa o restante em
  "Outras".
- Valores muito altos (até R$ 9.999.999.999.999,99): exibidos sem quebrar o layout.
- Movimentação registrada, alterada ou excluída em outra tela: ao voltar ao dashboard, os valores
  já refletem a mudança.
- Mês inválido no endereço da página (ex.: 2026-13): o dashboard abre no mês corrente.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: O dashboard DEVE exibir, para o mês selecionado, total de receitas, total de
  despesas e saldo (receitas − despesas), com os mesmos valores do resumo financeiro da
  funcionalidade 002 para o mesmo período.
- **FR-002**: O dashboard DEVE exibir, para receitas, despesas e saldo, a variação em relação ao
  mês anterior: percentual para receitas e despesas (com uma casa decimal) e sinalização de
  favorável/desfavorável (mais receita e menos despesa são favoráveis); para o saldo, a
  diferença em reais.
- **FR-003**: Quando a base de comparação do mês anterior for zero, a variação percentual DEVE ser
  substituída pela indicação "sem base de comparação".
- **FR-004**: O período do dashboard DEVE ser sempre um mês civil (não há intervalo livre de
  datas); o padrão é o mês corrente; o usuário DEVE poder ir para o mês anterior, o próximo,
  escolher mês e ano e voltar ao mês atual.
- **FR-005**: O mês selecionado DEVE ser refletido no endereço da página, permitindo recarregar ou
  compartilhar a visão; um mês inválido no endereço DEVE ser ignorado em favor do mês corrente.
- **FR-006**: O dashboard DEVE exibir a evolução mensal dos últimos 6 meses terminando no mês
  selecionado, com receitas, despesas e saldo de cada mês; meses sem movimentações aparecem com
  zero.
- **FR-007**: O dashboard DEVE exibir a composição das despesas do mês por categoria, em ordem
  decrescente de valor, com valor e percentual sobre o total de despesas; acima de 5 categorias,
  as demais são agrupadas em "Outras".
- **FR-008**: Escolher uma categoria na composição DEVE abrir a listagem de movimentações
  filtrada por essa categoria e pelo mês selecionado.
- **FR-009**: O dashboard DEVE exibir as 5 movimentações mais recentes do mês e um acesso à
  listagem completa filtrada pelo mês.
- **FR-010**: Mês sem movimentações DEVE exibir indicadores zerados e uma mensagem com acesso ao
  registro de movimentação.
- **FR-011**: Todos os valores DEVEM ser exatos em centavos, no formato `R$ 1.234,56` (negativos
  `-R$ 1.234,56`); percentuais com uma casa decimal e vírgula (ex.: `25,0%`); meses por extenso
  em português (ex.: "novembro de 2026").
- **FR-012**: Receitas e despesas (e saldo positivo/negativo, variação favorável/desfavorável)
  DEVEM ser distinguidos por mais de um recurso visual (cor e rótulo, sinal ou ícone), nunca só
  por cor.
- **FR-013**: Os gráficos DEVEM ter alternativa acessível em texto (os mesmos valores legíveis
  sem depender do gráfico).
- **FR-014**: O dashboard DEVE passar a ser a página inicial da aplicação, com acesso pela
  navegação principal ao lado de Movimentações e Categorias.
- **FR-015**: Os valores DEVEM refletir o estado atual das movimentações sempre que o dashboard
  for aberto ou o mês for trocado (nenhum valor obsoleto).
- **FR-016**: A interface DEVE ser utilizável em celular, tablet e computador.
- **FR-017**: Falhas ao obter os dados DEVEM exibir mensagem clara em português, sem impedir a
  exibição dos blocos que carregaram com sucesso.

### Key Entities *(include if feature involves data)*

- **Indicadores do Mês** *(calculado)*: mês de referência, total de receitas, total de despesas,
  saldo e as variações em relação ao mês anterior.
- **Evolução Mensal** *(calculada)*: sequência de 6 meses, cada um com receitas, despesas e saldo.
- **Composição de Despesas** *(calculada)*: para o mês, lista de categorias com valor e percentual
  sobre o total de despesas, mais o grupo "Outras".
- Reutiliza **Movimentação** e **Categoria** (funcionalidades 001 e 002); nada novo é armazenado.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Ao abrir a aplicação, o usuário identifica receitas, despesas e saldo do mês em menos
  de 5 segundos, sem rolar a página em telas a partir de 360 px de largura.
- **SC-002**: Em 100% dos casos de teste, os indicadores do mês coincidem centavo a centavo com o
  resumo financeiro da funcionalidade 002 para o mesmo período.
- **SC-003**: A soma dos valores da composição de despesas (incluindo "Outras") é igual ao total de
  despesas do mês em 100% dos casos, e os percentuais somam 100% (±0,1 por arredondamento).
- **SC-004**: Com até 5.000 movimentações cadastradas, o dashboard completo é exibido em até
  2 segundos e a troca de mês em até 1 segundo.
- **SC-005**: Após registrar, alterar ou excluir uma movimentação, o dashboard exibido em seguida
  reflete a mudança em 100% dos casos.
- **SC-006**: Todos os cenários de aceitação são verificados por testes automatizados aprovados.
- **SC-007**: Em teste com usuários, ao menos 90% identificam corretamente, sem ajuda, se o mês
  está com saldo positivo ou negativo e qual categoria concentrou mais despesas.

## Assumptions

- Mesmo contexto das funcionalidades anteriores: usuário único, sem autenticação.
- "Mês" é o mês civil (do dia 1º ao último dia), coerente com o período padrão da 002.
- O dashboard apenas lê dados: não registra, altera nem exclui movimentações (isso continua na
  tela de Movimentações).
- A evolução usa janela fixa de 6 meses; não há seleção do tamanho da janela nesta etapa.
- O cálculo de receitas, despesas e saldo segue exatamente as regras da 002 (RN09, RN10);
  os indicadores do mês reutilizam o resumo financeiro existente.
- Composição apenas de despesas (receitas costumam ter poucas categorias); composição de receitas
  fica para os relatórios.
- Datas futuras entram no mês em que caem (decisão da 002).
- A tela de Movimentações continua acessível pela navegação e mantém seu próprio resumo.
- Fora do escopo: intervalo livre de datas no dashboard, receitas por categoria, relatórios
  exportáveis, orçamento mensal, metas, comparações anuais,
  projeções, alertas e notificações, autenticação, integrações externas.
