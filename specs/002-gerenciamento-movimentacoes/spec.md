# Feature Specification: Gerenciamento de Movimentações Financeiras

**Feature Branch**: `002-gerenciamento-movimentacoes`

**Created**: 2026-12-01

**Status**: Draft

**Input**: User description: "Gerenciamento de Movimentações Financeiras — registrar, consultar,
alterar, excluir e filtrar (tipo, categoria, período) receitas e despesas associadas a categorias
cadastradas, e consultar o resumo financeiro (total de receitas, total de despesas e saldo) de um
período."

## Clarifications

### Session 2026-12-01

- Q: Quando o usuário filtra a lista por tipo ou categoria, o resumo também deve respeitar esses
  filtros, ou só o período? → A: Só o período; os filtros de tipo/categoria afetam apenas a lista.
- Q: Ao abrir a página de movimentações sem nenhum filtro, qual período mostrar? → A: Mês
  corrente (do dia 1º ao último dia do mês); o usuário pode limpar as datas para ver todo o
  histórico.
- Q: O sistema deve aceitar movimentações com data futura? → A: Sim, normalmente; entram na lista
  e no resumo do período em que caem.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Registrar receitas e despesas (Priority: P1)

O usuário registra uma entrada ou saída de dinheiro informando descrição, valor, data, tipo
(RECEITA ou DESPESA) e uma categoria compatível com o tipo, inclusive com datas passadas.

**Why this priority**: é o núcleo do módulo; sem registros não há histórico, filtros nem resumo.

**Independent Test**: com categorias de receita e de despesa cadastradas, registrar uma receita e
uma despesa e verificar que passam a existir com os dados informados; tentar registros inválidos e
verificar que são recusados com mensagem clara.

**Acceptance Scenarios**:

1. **Given** existe a categoria "Salário" (RECEITA), **When** o usuário registra "Salário de
   novembro", R$ 5.000,00, 05/11/2026, tipo RECEITA, categoria "Salário", **Then** a movimentação
   é criada, recebe um identificador e é exibida com os dados informados. *(Critério 1)*
2. **Given** existe a categoria "Alimentação" (DESPESA), **When** o usuário registra "Supermercado",
   R$ 350,75, tipo DESPESA, categoria "Alimentação", **Then** a movimentação é criada. *(Critério 2)*
3. **Given** o formulário de registro, **When** o usuário informa valor R$ 0,00 ou negativo,
   **Then** o registro é recusado com a mensagem de que o valor deve ser maior que zero.
   *(Critério 3, RN02)*
4. **Given** o formulário de registro, **When** a categoria informada não existe (ex.: foi excluída
   em outro acesso), **Then** o registro é recusado informando que a categoria não foi encontrada.
   *(Critério 4, RN04, RN07)*
5. **Given** existe "Alimentação" (DESPESA), **When** o usuário registra uma RECEITA com a categoria
   "Alimentação" (ou uma DESPESA com uma categoria de RECEITA), **Then** o registro é recusado
   informando que o tipo da categoria não corresponde ao tipo da movimentação. *(Critério 5, RN05,
   RN06)*
6. **Given** a data de hoje é 01/12/2026, **When** o usuário registra uma despesa com data
   15/03/2026, **Then** o registro é aceito. *(RN11)*
7. **Given** o formulário de registro, **When** o usuário deixa de informar descrição, valor, data,
   tipo ou categoria, **Then** o registro é recusado indicando cada campo obrigatório ausente.
   *(RN01)*

---

### User Story 2 - Consultar e filtrar o histórico de movimentações (Priority: P1)

O usuário visualiza suas movimentações em ordem cronológica decrescente, consulta uma movimentação
específica e filtra o histórico por tipo, categoria e período, combinando os filtros.

**Why this priority**: o histórico é o motivo de registrar; filtrar é essencial para encontrar
lançamentos e entender os gastos.

**Independent Test**: com movimentações de tipos, categorias e datas variadas, listar todas, aplicar
cada filtro isoladamente e combinado, e consultar uma movimentação pelo identificador.

**Acceptance Scenarios**:

1. **Given** existem movimentações em 10/11, 05/11 e 20/10/2026, **When** o usuário lista sem
   filtros (datas limpas), **Then** todas são exibidas na ordem 10/11, 05/11, 20/10, cada uma com descrição, valor
   em R$, data em DD/MM/AAAA, tipo e nome da categoria. *(Critério 6, RF02)*
2. **Given** existe uma movimentação com identificador conhecido, **When** o usuário a consulta,
   **Then** são exibidos descrição, valor, data, tipo e categoria. *(Critério 7)*
3. **Given** não existe movimentação com o identificador informado, **When** o usuário a consulta,
   **Then** o sistema informa que a movimentação não foi encontrada.
4. **Given** existem receitas e despesas, **When** o usuário filtra por DESPESA, **Then** apenas
   despesas são exibidas. *(Critério 10)*
5. **Given** existem movimentações em várias categorias, **When** o usuário filtra pela categoria
   "Alimentação", **Then** apenas as movimentações dessa categoria são exibidas. *(Critério 11)*
6. **Given** existem movimentações em 31/10, 01/11, 30/11 e 01/12/2026, **When** o usuário filtra o
   período de 01/11/2026 a 30/11/2026, **Then** são exibidas apenas as de 01/11 e 30/11 (datas
   inicial e final incluídas). *(Critério 12)*
7. **Given** os filtros tipo DESPESA, categoria "Alimentação" e período de novembro, **When**
   aplicados juntos, **Then** são exibidas apenas as despesas de "Alimentação" em novembro.
8. **Given** o usuário informa data inicial posterior à data final, **When** aplica o filtro,
   **Then** a consulta é recusada com mensagem indicando que a data inicial deve ser anterior ou
   igual à final.
9. **Given** hoje é 01/12/2026 e o endereço da página não tem filtros, **When** o usuário abre a
   listagem, **Then** o período 01/12/2026 a 31/12/2026 é aplicado à lista e ao resumo; ao limpar
   as datas, todo o histórico é exibido.
10. **Given** nenhuma movimentação atende aos filtros, **When** o usuário consulta, **Then** é
   exibida a mensagem "Nenhuma movimentação encontrada.".

---

### User Story 3 - Consultar o resumo financeiro do período (Priority: P1)

O usuário vê, para o período selecionado, o total de receitas, o total de despesas e o saldo
(receitas − despesas).

**Why this priority**: responde à pergunta central do usuário ("quanto entrou, quanto saiu e quanto
sobrou?") e é a base reutilizável para o futuro dashboard.

**Independent Test**: com movimentações conhecidas dentro e fora de um período, consultar o resumo
do período e conferir os três valores calculados manualmente.

**Acceptance Scenarios**:

1. **Given** em novembro/2026 existem receitas de R$ 5.000,00 e R$ 800,50 e despesas de R$ 350,75
   e R$ 1.200,00, e em outubro existe uma despesa de R$ 99,90, **When** o usuário consulta o resumo
   de 01/11/2026 a 30/11/2026, **Then** são exibidos total de receitas R$ 5.800,50, total de
   despesas R$ 1.550,75 e saldo R$ 4.249,75. *(Critérios 13, 14, 15, RN09, RN10)*
2. **Given** em um período as despesas superam as receitas, **When** o usuário consulta o resumo,
   **Then** o saldo é exibido como valor negativo, com destaque visual de saldo negativo.
3. **Given** não há movimentações no período, **When** o usuário consulta o resumo, **Then** os três
   valores são R$ 0,00.
4. **Given** o resumo de novembro na tela mostra saldo R$ 4.249,75, **When** o usuário filtra a
   lista pela categoria "Alimentação", **Then** a lista mostra só essa categoria e o resumo continua
   R$ 5.800,50 / R$ 1.550,75 / R$ 4.249,75.
5. **Given** valores com centavos que somados gerariam erro de arredondamento em cálculo impreciso
   (ex.: R$ 0,10 + R$ 0,20), **When** o resumo é calculado, **Then** o total é exatamente R$ 0,30.
   *(RN08)*

---

### User Story 4 - Alterar uma movimentação (Priority: P2)

O usuário corrige qualquer dado de uma movimentação: descrição, valor, data, tipo e categoria.

**Why this priority**: correções são frequentes, mas o módulo já entrega valor sem elas.

**Independent Test**: alterar valor, data, tipo e categoria de uma movimentação e verificar a
mudança na consulta e no resumo; tentar alterações inválidas e verificar a recusa.

**Acceptance Scenarios**:

1. **Given** existe a despesa "Supermercado", R$ 350,75, **When** o usuário altera o valor para
   R$ 420,00 e a data para 12/11/2026, **Then** a movimentação passa a exibir os novos dados e
   mantém o identificador. *(Critério 8)*
2. **Given** o resumo de novembro mostra despesas de R$ 1.550,75, **When** o usuário altera uma
   despesa de novembro de R$ 350,75 para R$ 420,00, **Then** o resumo de novembro passa a mostrar
   despesas de R$ 1.620,00 e o saldo é recalculado. *(Critério 16, RN12)*
3. **Given** uma despesa da categoria "Alimentação", **When** o usuário muda o tipo para RECEITA e
   escolhe a categoria "Freelance" (RECEITA), **Then** a alteração é aceita. *(RF04)*
4. **Given** uma despesa da categoria "Alimentação", **When** o usuário muda o tipo para RECEITA
   mantendo "Alimentação", **Then** a alteração é recusada por incompatibilidade de tipo.
   *(RN05, RN06)*
5. **Given** uma movimentação existente, **When** o usuário altera o valor para zero ou negativo,
   **Then** a alteração é recusada e os dados anteriores permanecem. *(RN02)*
6. **Given** não existe movimentação com o identificador informado, **When** o usuário tenta
   alterá-la, **Then** o sistema informa que a movimentação não foi encontrada.

---

### User Story 5 - Excluir uma movimentação (Priority: P2)

O usuário remove definitivamente uma movimentação lançada por engano, após confirmar.

**Why this priority**: necessária para manter o histórico correto, porém menos frequente.

**Independent Test**: excluir uma movimentação e verificar que ela some da listagem e do resumo.

**Acceptance Scenarios**:

1. **Given** existe uma movimentação, **When** o usuário confirma a exclusão, **Then** ela é
   removida e não aparece mais nas consultas. *(Critério 9)*
2. **Given** o resumo de novembro inclui uma receita de R$ 800,50, **When** o usuário exclui essa
   receita, **Then** o total de receitas e o saldo de novembro diminuem R$ 800,50. *(Critério 16)*
3. **Given** o usuário solicitou a exclusão, **When** cancela a confirmação, **Then** a movimentação
   permanece inalterada.
4. **Given** não existe movimentação com o identificador informado, **When** o usuário tenta
   excluí-la, **Then** o sistema informa que a movimentação não foi encontrada.
5. **Given** a última movimentação de uma categoria foi excluída, **When** o usuário tenta excluir a
   categoria, **Then** a exclusão da categoria passa a ser permitida (regra da funcionalidade 001).

---

### Edge Cases

- Valor com mais de duas casas decimais (ex.: 10,555): recusado com mensagem indicando o máximo de
  duas casas decimais (não há arredondamento silencioso).
- Valor acima do máximo suportado (R$ 9.999.999.999.999,99): recusado com mensagem indicando o
  limite.
- Descrição vazia ou só com espaços: recusada como ausente; espaços no início/fim são removidos;
  descrição acima de 255 caracteres (após remover espaços) é recusada.
- Data em formato inválido ou inexistente (ex.: 31/02/2026): recusada.
- Data futura: aceita (lançamentos programados), sem marcação especial; entra na lista e no
  resumo do período em que cai (ex.: aluguel de 10/01/2027 aparece no resumo de janeiro/2027).
- Filtro com apenas data inicial ou apenas data final: aceito como período aberto ("a partir de" /
  "até").
- Filtro por categoria inexistente: recusado informando que a categoria não foi encontrada.
- Filtro com tipo inválido: recusado indicando os tipos válidos (RECEITA, DESPESA).
- Várias movimentações na mesma data: ordenadas da registrada mais recentemente para a mais antiga.
- Categoria renomeada (funcionalidade 001): as movimentações passam a exibir o novo nome.
- Categoria excluída por outro acesso durante o preenchimento do formulário: o registro é recusado
  informando que a categoria não foi encontrada.
- Alteração do tipo no formulário: a lista de categorias passa a mostrar apenas as do novo tipo e a
  categoria selecionada é limpa se for incompatível.
- Ainda não existe nenhuma categoria do tipo escolhido: o formulário informa que é preciso cadastrar
  uma categoria desse tipo antes e oferece o caminho para o cadastro de categorias.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: O sistema DEVE permitir registrar uma movimentação com descrição, valor, data, tipo
  (RECEITA ou DESPESA) e categoria, todos obrigatórios. *(RF01, RN01, RN03)*
- **FR-002**: O sistema DEVE atribuir a cada movimentação um identificador único.
- **FR-003**: O sistema DEVE recusar valores iguais ou inferiores a zero, com mais de duas casas
  decimais ou acima de R$ 9.999.999.999.999,99. *(RN02)*
- **FR-004**: O sistema DEVE remover espaços no início e no fim da descrição, recusar descrição
  vazia ou só com espaços e limitar a descrição a 255 caracteres.
- **FR-005**: O sistema DEVE recusar movimentações cuja categoria não exista. *(RN04, RN07)*
- **FR-006**: O sistema DEVE recusar movimentações cujo tipo seja diferente do tipo da categoria
  associada, tanto no registro quanto na alteração. *(RN05, RN06)*
- **FR-007**: O sistema DEVE aceitar datas passadas, presentes e futuras, desde que sejam datas de
  calendário válidas; movimentações futuras entram na lista e no resumo do período em que caem,
  como qualquer outra. *(RN11)*
- **FR-008**: O sistema DEVE permitir listar as movimentações em ordem cronológica decrescente
  (data mais recente primeiro; na mesma data, a registrada mais recentemente primeiro), exibindo
  descrição, valor, data, tipo e nome da categoria. *(RF02)*
- **FR-009**: O sistema DEVE permitir consultar uma movimentação pelo identificador. *(RF03)*
- **FR-010**: O sistema DEVE permitir filtrar a listagem por tipo, por categoria e por período
  (data inicial e/ou final, ambas inclusivas), isoladamente ou combinados. *(RF06, RF07, RF08)*
- **FR-011**: O sistema DEVE recusar filtros inválidos: tipo diferente de RECEITA/DESPESA,
  categoria inexistente ou data inicial posterior à data final.
- **FR-012**: O sistema DEVE fornecer o resumo financeiro de um período com total de receitas,
  total de despesas e saldo (receitas − despesas), considerando exclusivamente as movimentações
  com data dentro do período (inclusive); sem período informado, o resumo considera todo o
  histórico. Os filtros de tipo e categoria NÃO alteram o resumo, apenas a lista.
  *(RF09, RN09, RN10)*
- **FR-013**: Todos os valores monetários e totais DEVEM ser armazenados e calculados com
  precisão decimal exata em centavos, sem erros de arredondamento. *(RN08, RNF05)*
- **FR-014**: O sistema DEVE permitir alterar descrição, valor, data, tipo e categoria de uma
  movimentação existente, aplicando as mesmas validações do registro. *(RF04)*
- **FR-015**: O sistema DEVE permitir excluir definitivamente uma movimentação, mediante
  confirmação do usuário na interface. *(RF05)*
- **FR-016**: Consultas, filtros e resumos DEVEM refletir imediatamente qualquer registro,
  alteração ou exclusão, sem valores obsoletos. *(RN12, Critério 16)*
- **FR-017**: O sistema DEVE informar que a movimentação não foi encontrada quando uma consulta,
  alteração ou exclusão referenciar um identificador inexistente.
- **FR-018**: Toda operação recusada DEVE apresentar mensagem clara, em português, indicando o
  motivo e, para erros de preenchimento, o campo correspondente; o formato das mensagens de erro
  DEVE ser o mesmo adotado na funcionalidade 001.
- **FR-019**: A interface DEVE exibir valores no formato monetário brasileiro (ex.: R$ 1.234,56)
  e datas no formato DD/MM/AAAA. Saldo negativo é exibido como `-R$ 1.234,56`; na lista, o valor
  das receitas é precedido de `+ ` e o das despesas de `- ` (ex.: `+ R$ 5.000,00`,
  `- R$ 350,75`), sempre com hífen comum. *(RNF07, RNF08)*
- **FR-020**: A interface DEVE distinguir visualmente receitas e despesas (e saldo positivo e
  negativo) por mais de um recurso visual (ex.: cor e rótulo/sinal), não apenas cor.
- **FR-021**: A interface DEVE oferecer: página de listagem com filtros (período, tipo, categoria)
  e o resumo do período filtrado; formulário de registro; formulário de edição; ação de exclusão
  com confirmação. *(Seção 7)*
- **FR-022**: No formulário, a seleção de categoria DEVE oferecer apenas categorias do tipo
  escolhido, e a categoria selecionada DEVE ser limpa quando o tipo for alterado para um
  incompatível.
- **FR-023**: Os filtros aplicados DEVEM ser refletidos no endereço da página, permitindo
  recarregar ou compartilhar a visão filtrada. Ao abrir a listagem sem filtros no endereço, o
  período padrão é o mês corrente (do dia 1º ao último dia do mês); o usuário DEVE poder limpar
  as datas para ver todo o histórico (lista e resumo sem período).
- **FR-024**: A aplicação DEVE oferecer navegação entre as páginas de Movimentações e de
  Categorias.
- **FR-025**: A interface DEVE ser utilizável em celular, tablet e computador. *(RNF06)*
- **FR-026**: A exclusão de uma categoria com movimentações associadas DEVE continuar sendo
  impedida (regra existente da funcionalidade 001).

### Key Entities *(include if feature involves data)*

- **Movimentação**: registro de uma entrada (RECEITA) ou saída (DESPESA) de dinheiro. Atributos:
  identificador, descrição (obrigatória, até 255 caracteres), valor (positivo, em reais com
  centavos), data (dia do calendário, sem horário), tipo (RECEITA ou DESPESA) e categoria
  (obrigatória, do mesmo tipo). Já existe em forma mínima desde a funcionalidade 001 e é
  completada nesta funcionalidade.
- **Categoria** *(funcionalidade 001, reutilizada)*: agrupa movimentações; possui nome, tipo
  (imutável) e descrição. Uma categoria tem 0..N movimentações; cada movimentação pertence a
  exatamente uma categoria do mesmo tipo.
- **Resumo Financeiro** *(calculado, não armazenado)*: período consultado (data inicial e final,
  opcionais), total de receitas, total de despesas e saldo.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: O usuário consegue registrar uma nova movimentação em menos de 30 segundos.
- **SC-002**: 100% das tentativas de registro ou alteração inválidas (valor ≤ 0, categoria
  inexistente, tipo incompatível com a categoria, campos obrigatórios ausentes) são recusadas,
  sem nenhum dado inválido persistido.
- **SC-003**: Os totais e o saldo do resumo coincidem, centavo a centavo, com o cálculo manual em
  100% dos casos de teste, incluindo somas de valores fracionários.
- **SC-004**: Após registrar, alterar ou excluir uma movimentação, a listagem e o resumo exibidos em
  seguida já refletem a mudança em 100% dos casos.
- **SC-005**: Com até 5.000 movimentações cadastradas, a listagem filtrada e o resumo aparecem em
  até 2 segundos.
- **SC-006**: Os 16 critérios de aceitação da descrição da funcionalidade são verificados por
  testes automatizados, todos aprovados.
- **SC-007**: As telas de movimentações podem ser usadas sem rolagem horizontal em larguras a
  partir de 360 pixels.
- **SC-008**: Em teste com usuários, ao menos 90% identificam corretamente, sem ajuda, se um
  lançamento listado é receita ou despesa e se o saldo do período é positivo ou negativo.

## Assumptions

- Mesmo contexto da funcionalidade 001: usuário único, sem autenticação; todas as movimentações
  são do mesmo usuário.
- A estrutura mínima de movimentação criada na funcionalidade 001 (descrição, valor, data, tipo e
  vínculo obrigatório com categoria) é reaproveitada e completada; dados já existentes nela são
  preservados.
- O tipo da movimentação é informado pelo usuário (RF01) e validado contra o tipo da categoria,
  em vez de ser deduzido da categoria.
- Valores: positivos, com no máximo 2 casas decimais e até R$ 9.999.999.999.999,99 (limite já
  adotado no armazenamento da funcionalidade 001). Não há suporte a outras moedas.
- Datas são dias de calendário, sem horário nem fuso; datas futuras são aceitas.
- Sem paginação nesta etapa; o volume esperado para uso pessoal é de dezenas a poucos milhares de
  movimentações (meta de desempenho em SC-005).
- Na interface, o resumo acompanha o período filtrado na listagem (ver Clarifications).
- A página inicial da aplicação passa a ser a listagem de movimentações; Categorias continua
  acessível pela navegação.
- A exclusão é definitiva (sem lixeira).
- O resumo é um recurso reutilizável pelo futuro dashboard e relatórios (Seção 8), sem gráficos
  nesta etapa.
- A forma de disponibilização (API REST), a persistência em PostgreSQL com mapeamento objeto-
  relacional, a representação decimal exata de valores (RN08, RNF05) e os códigos de resposta
  adequados (RNF01–RNF04) seguem a Constituição e as decisões da funcionalidade 001 e serão
  detalhados no plano técnico.
- Fora do escopo: dashboard gráfico, relatórios gráficos por categoria, orçamento mensal, metas,
  integração bancária, importação de extratos e autenticação.
