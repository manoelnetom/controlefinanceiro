# Feature Specification: Gerenciamento de Categorias

**Feature Branch**: `001-gerenciamento-categorias`

**Created**: 2026-12-01

**Status**: Draft

**Input**: User description: "Gerenciamento de Categorias — permitir o cadastro, consulta, alteração,
exclusão e filtragem por tipo (RECEITA/DESPESA) de categorias financeiras, preparando-as para uso
futuro pelo módulo de movimentações financeiras."

## Clarifications

### Session 2026-12-01

- Q: Esta entrega deve incluir as telas web de categorias, ou só o backend? → A: Backend (API) +
  telas web de categorias (listar, filtrar, cadastrar, editar, excluir).
- Q: Como verificar se uma categoria está "em uso" antes de excluí-la, sem o módulo de
  movimentações? → A: Criar já a estrutura mínima de movimentação vinculada à categoria (sem telas
  nem cadastro); a verificação consulta essa estrutura.
- Q: Na verificação de nome duplicado, acentos devem contar? → A: Não; a comparação ignora
  acentos, maiúsculas/minúsculas e espaços nas pontas ("Saude" e "Saúde" do mesmo tipo são
  duplicadas).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Cadastrar categorias de receita e de despesa (Priority: P1)

O usuário cria as categorias que usará para organizar suas finanças (ex.: "Salário" como RECEITA,
"Alimentação" como DESPESA), informando nome, tipo e, se desejar, uma descrição.

**Why this priority**: sem categorias cadastradas nenhuma outra operação faz sentido, e o futuro
módulo de movimentações depende delas. É o menor incremento que entrega valor.

**Independent Test**: cadastrar uma categoria de cada tipo e verificar que ambas passam a existir
com os dados informados; tentar cadastros inválidos e verificar que são recusados com mensagem clara.

**Acceptance Scenarios**:

1. **Given** não existe a categoria "Salário" do tipo RECEITA, **When** o usuário cadastra
   "Salário" com tipo RECEITA, **Then** a categoria é criada, recebe um identificador e é exibida
   com nome, tipo e descrição informados. *(Critério 1)*
2. **Given** não existe a categoria "Alimentação" do tipo DESPESA, **When** o usuário cadastra
   "Alimentação" com tipo DESPESA e descrição "Mercado e restaurantes", **Then** a categoria é
   criada com sucesso. *(Critério 2)*
3. **Given** o formulário de cadastro, **When** o usuário envia sem nome, com nome vazio ou só com
   espaços, **Then** o cadastro é recusado e a mensagem informa que o nome é obrigatório.
   *(Critério 3, RN01, RN02)*
4. **Given** o formulário de cadastro, **When** o usuário envia sem tipo ou com tipo diferente de
   RECEITA/DESPESA, **Then** o cadastro é recusado com mensagem indicando os tipos válidos. *(RN04)*
5. **Given** já existe "Alimentação" do tipo DESPESA, **When** o usuário tenta cadastrar
   "alimentação " do tipo DESPESA, **Then** o cadastro é recusado com mensagem informando que já
   existe uma categoria com esse nome e tipo. *(Critério 4, RN03)*
6. **Given** já existe "Investimentos" do tipo DESPESA, **When** o usuário cadastra
   "Investimentos" do tipo RECEITA, **Then** o cadastro é aceito, pois o tipo é diferente. *(RN03)*

---

### User Story 2 - Consultar e filtrar categorias (Priority: P1)

O usuário visualiza todas as categorias cadastradas, consulta os detalhes de uma categoria
específica e filtra a lista para ver apenas categorias de RECEITA ou de DESPESA.

**Why this priority**: o usuário precisa ver o que já cadastrou para evitar duplicações e escolher
categorias; a consulta também confirma o resultado do cadastro.

**Independent Test**: com categorias de ambos os tipos cadastradas, listar todas, filtrar por cada
tipo e consultar uma categoria pelo identificador, conferindo os resultados.

**Acceptance Scenarios**:

1. **Given** existem 3 categorias de RECEITA e 4 de DESPESA, **When** o usuário lista as
   categorias sem filtro, **Then** as 7 categorias são exibidas em ordem alfabética de nome.
   *(Critério 5)*
2. **Given** a mesma situação, **When** o usuário filtra por RECEITA, **Then** apenas as 3
   categorias de RECEITA são exibidas; ao filtrar por DESPESA, apenas as 4 de DESPESA. *(Critério 8)*
3. **Given** existe uma categoria com identificador conhecido, **When** o usuário a consulta pelo
   identificador, **Then** são exibidos seu nome, tipo e descrição. *(Critério 6)*
4. **Given** não existe categoria com o identificador informado, **When** o usuário a consulta,
   **Then** o sistema informa que a categoria não foi encontrada.
5. **Given** não há categorias cadastradas (ou nenhuma do tipo filtrado), **When** o usuário lista,
   **Then** é exibida uma lista vazia com uma mensagem indicando que não há categorias.

---

### User Story 3 - Alterar nome e descrição de uma categoria (Priority: P2)

O usuário corrige ou ajusta o nome e a descrição de uma categoria existente, sem alterar seu tipo.

**Why this priority**: importante para manutenção, mas o sistema já entrega valor sem ela.

**Independent Test**: alterar nome e descrição de uma categoria e verificar a mudança na consulta;
tentar alterar o tipo e verificar que é recusado.

**Acceptance Scenarios**:

1. **Given** existe "Mercado" do tipo DESPESA, **When** o usuário altera o nome para "Supermercado"
   e a descrição para "Compras do mês", **Then** a categoria passa a exibir os novos valores e
   mantém o mesmo identificador e tipo. *(Critério 7)*
2. **Given** uma categoria existente, **When** o usuário tenta alterar seu tipo, **Then** a
   operação é recusada com mensagem informando que o tipo não pode ser alterado após a criação.
   *(RF04)*
3. **Given** existem "Lazer" e "Viagem" do tipo DESPESA, **When** o usuário renomeia "Viagem" para
   "Lazer", **Then** a alteração é recusada por duplicidade de nome e tipo. *(RN03)*
4. **Given** uma categoria existente, **When** o usuário altera o nome para vazio ou só espaços,
   **Then** a alteração é recusada informando que o nome é obrigatório. *(RN01, RN02)*
5. **Given** não existe categoria com o identificador informado, **When** o usuário tenta
   alterá-la, **Then** o sistema informa que a categoria não foi encontrada.

---

### User Story 4 - Excluir categorias não utilizadas (Priority: P2)

O usuário remove categorias que não usa mais, desde que nenhuma movimentação financeira esteja
associada a elas.

**Why this priority**: mantém a lista organizada, mas não é necessária para o uso inicial.

**Independent Test**: excluir uma categoria sem movimentações e verificar que ela deixa de existir;
tentar excluir uma categoria com movimentação associada e verificar a recusa.

**Acceptance Scenarios**:

1. **Given** existe uma categoria sem movimentações associadas, **When** o usuário confirma a
   exclusão, **Then** a categoria é removida e não aparece mais nas consultas. *(Critério 9)*
2. **Given** existe uma categoria com ao menos uma movimentação associada, **When** o usuário tenta
   excluí-la, **Then** a exclusão é recusada com mensagem informando que a categoria possui
   movimentações associadas e não pode ser excluída. *(Critério 10, RN07, RN08)*
3. **Given** não existe categoria com o identificador informado, **When** o usuário tenta
   excluí-la, **Then** o sistema informa que a categoria não foi encontrada.
4. **Given** o usuário solicitou a exclusão, **When** ele cancela a confirmação, **Then** a
   categoria permanece inalterada.

---

### Edge Cases

- Nome com espaços no início/fim: os espaços são desconsiderados ao salvar e ao verificar
  duplicidade ("  Saúde  " equivale a "Saúde").
- Diferença apenas de maiúsculas/minúsculas ou de acentos: "SAÚDE", "saúde" e "Saude" do mesmo
  tipo são consideradas duplicadas.
- Alterar uma categoria mantendo o próprio nome (ou mudando só a capitalização) não deve ser
  tratado como duplicidade com ela mesma.
- Nome ou descrição acima do tamanho máximo: a operação é recusada com mensagem indicando o limite.
- Filtro com tipo inválido (diferente de RECEITA/DESPESA): a consulta é recusada com mensagem
  indicando os tipos válidos.
- Descrição vazia ou só com espaços: tratada como ausência de descrição.
- Duas solicitações simultâneas de cadastro da mesma categoria: apenas uma deve ser aceita.
- Categoria excluída por outro acesso enquanto o usuário a edita: a alteração informa que a
  categoria não foi encontrada.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: O sistema DEVE permitir cadastrar uma categoria informando nome (obrigatório), tipo
  (obrigatório: RECEITA ou DESPESA) e descrição (opcional). *(RF01)*
- **FR-002**: O sistema DEVE atribuir a cada categoria cadastrada um identificador único.
- **FR-003**: O sistema DEVE recusar nomes ausentes, vazios ou compostos apenas de espaços.
  *(RN01, RN02)*
- **FR-004**: O sistema DEVE remover espaços no início e no fim do nome e da descrição antes de
  salvar.
- **FR-005**: O sistema DEVE recusar o cadastro ou alteração que resulte em duas categorias com o
  mesmo nome e o mesmo tipo, comparando nomes sem diferenciar maiúsculas/minúsculas nem acentos
  e desconsiderando espaços no início/fim. O nome é salvo como digitado (sem os espaços nas
  pontas), preservando acentos e capitalização. *(RN03)*
- **FR-006**: O sistema DEVE recusar categorias sem tipo ou com tipo diferente de RECEITA ou
  DESPESA. *(RN04)*
- **FR-007**: O sistema DEVE limitar o nome a 100 caracteres e a descrição a 255 caracteres.
- **FR-008**: O sistema DEVE permitir listar todas as categorias cadastradas, ordenadas
  alfabeticamente pelo nome. *(RF02)*
- **FR-009**: O sistema DEVE permitir filtrar a lista de categorias por tipo (RECEITA ou DESPESA).
  *(RF06)*
- **FR-010**: O sistema DEVE permitir consultar uma categoria pelo seu identificador, exibindo
  nome, tipo e descrição. *(RF03)*
- **FR-011**: O sistema DEVE permitir alterar apenas o nome e a descrição de uma categoria
  existente, aplicando as mesmas validações do cadastro. *(RF04)*
- **FR-012**: O sistema DEVE recusar qualquer tentativa de alterar o tipo de uma categoria após
  sua criação, informando o motivo. *(RF04)*
- **FR-013**: O sistema DEVE permitir excluir uma categoria somente se ela não estiver associada a
  nenhuma movimentação financeira; o próprio armazenamento também DEVE impedir a remoção de uma
  categoria referenciada por movimentações. *(RF05, RN07)*
- **FR-014**: A interface DEVE solicitar confirmação do usuário antes de excluir uma categoria.
- **FR-015**: O sistema DEVE informar que a categoria não foi encontrada quando uma consulta,
  alteração ou exclusão referenciar um identificador inexistente.
- **FR-016**: Toda operação recusada DEVE apresentar uma mensagem clara, em português, indicando o
  motivo (campo inválido, duplicidade, tipo imutável, categoria em uso ou não encontrada). *(RN08)*
- **FR-017**: Cada categoria DEVE informar se é compatível com um tipo de movimentação (compatível
  somente quando os tipos são iguais), para que o futuro módulo de movimentações aceite apenas
  categorias de RECEITA para receitas e de DESPESA para despesas. *(RN05, RN06)*
- **FR-018**: As categorias DEVEM ser armazenadas de forma persistente, permanecendo disponíveis
  após o encerramento e reinício da aplicação. *(RNF04)*
- **FR-019**: As operações DEVEM preservar a consistência dos dados: uma operação recusada não pode
  deixar alterações parciais. *(RNF02)*
- **FR-020**: A interface de gerenciamento de categorias DEVE ser utilizável em telas de celular,
  tablet e computador. *(RNF03)*
- **FR-021**: Esta entrega DEVE incluir, além do serviço de backend, as telas web de categorias:
  listagem com filtro por tipo, cadastro, edição e exclusão (com confirmação), exibindo as
  mensagens de validação e de erro retornadas pelo sistema.
- **FR-022**: Esta entrega DEVE criar a estrutura mínima de armazenamento de movimentações
  financeiras com vínculo obrigatório a uma categoria, sem telas nem operações de cadastro para o
  usuário. É essa estrutura que determina se uma categoria está "em uso" (FR-013).

### Key Entities *(include if feature involves data)*

- **Categoria**: agrupamento usado para classificar movimentações financeiras. Atributos:
  identificador (único, gerado pelo sistema), nome (obrigatório, até 100 caracteres), tipo
  (RECEITA ou DESPESA, imutável após a criação) e descrição (opcional, até 255 caracteres).
  Unicidade: a combinação nome + tipo é única (sem diferenciar maiúsculas/minúsculas nem acentos).
- **Tipo de Movimentação**: conjunto fechado de valores — RECEITA e DESPESA — compartilhado por
  categorias e movimentações (também chamado de "tipo da categoria" quando aplicado a uma categoria).
- **Movimentação Financeira** *(estrutura mínima nesta etapa; cadastro e telas fora do escopo)*:
  cada movimentação pertence a exatamente uma categoria de mesmo tipo; uma categoria pode ter
  várias movimentações. A existência dessa associação impede a exclusão da categoria. Nesta etapa
  existe apenas o registro com seus atributos essenciais (descrição, valor, data, tipo) e o
  vínculo com a categoria, que serão completados pelo módulo de movimentações.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: O usuário consegue cadastrar uma nova categoria em menos de 30 segundos.
- **SC-002**: 100% das tentativas de cadastro inválido (sem nome, nome em branco, tipo inválido ou
  duplicado) são recusadas, sem nenhuma categoria inválida ou duplicada persistida.
- **SC-003**: 100% das tentativas de excluir categorias com movimentações associadas são recusadas.
- **SC-004**: Toda operação recusada exibe uma mensagem que identifica o motivo; em teste com
  usuários, ao menos 90% conseguem corrigir o problema na primeira nova tentativa.
- **SC-005**: A lista de categorias e o resultado de um filtro aparecem em até 1 segundo para até
  500 categorias cadastradas.
- **SC-006**: Os 10 critérios de aceitação da descrição da funcionalidade são verificados por
  testes automatizados, todos aprovados.
- **SC-007**: As telas de categorias podem ser usadas sem rolagem horizontal em larguras a partir
  de 360 pixels.

## Assumptions

- A aplicação tem um único usuário e não há autenticação nesta etapa; as categorias são globais.
- O módulo de movimentações financeiras (cadastro e telas) ainda não existe. A regra de "categoria
  em uso" (RN07) é aplicada já nesta etapa sobre a estrutura mínima de movimentações (FR-022),
  cujos registros, nos testes, são inseridos diretamente para verificar o critério 10 de ponta a
  ponta. A compatibilidade de tipo (RN05/RN06) será aplicada pelo módulo de movimentações.
- Os limites de 100 caracteres (nome) e 255 caracteres (descrição) são padrões razoáveis e podem
  ser ajustados no planejamento.
- A tentativa de alterar o tipo é recusada com mensagem, em vez de ser ignorada silenciosamente.
- A exclusão é definitiva (não há lixeira nem desativação lógica).
- Nenhuma categoria padrão é pré-cadastrada; o usuário cria todas as suas categorias.
- Não há paginação na listagem nesta etapa, dado o volume esperado (dezenas de categorias).
- A forma de disponibilização (API REST), a stack, a persistência em banco relacional e os códigos
  de resposta adequados (RNF01, RNF04, RNF05) seguem a Constituição do projeto e serão detalhados no
  plano técnico.
- Fora do escopo: cadastro de receitas e despesas, dashboard, relatórios, autenticação e
  integrações externas.
