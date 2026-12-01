# Meu Controle Financeiro — Constituição

## Propósito do Projeto

O **Meu Controle Financeiro** é uma aplicação web para gerenciamento de finanças pessoais, que
permite aos usuários registrar receitas e despesas, organizar suas movimentações financeiras e
acompanhar seus gastos ao longo do tempo.

O projeto tem finalidade didática: é utilizado para estudar o desenvolvimento de software
orientado por especificações (Spec-Driven Development) com o GitHub Spec Kit e ferramentas de
Inteligência Artificial.

## Princípios Fundamentais

### I. Simplicidade e Clareza

- A interface DEVE ser simples, intuitiva e de fácil utilização.
- O código DEVE priorizar legibilidade, organização e facilidade de manutenção.
- NÃO DEVEM ser introduzidas complexidades arquiteturais desnecessárias (camadas, padrões,
  bibliotecas ou serviços extras); toda complexidade adicional DEVE ser justificada no plano da
  funcionalidade.

**Justificativa**: o projeto é didático; soluções simples tornam o aprendizado e a revisão
efetivos e reduzem o custo de manutenção.

### II. Desenvolvimento Orientado por Especificações

- Toda funcionalidade DEVE possuir uma especificação aprovada antes de sua implementação.
- Cada especificação DEVE descrever objetivos, requisitos funcionais, requisitos não funcionais
  e critérios de aceitação verificáveis.
- A implementação DEVE respeitar a especificação aprovada; divergências DEVEM ser resolvidas
  atualizando primeiro a especificação.
- Alterações de requisitos DEVEM resultar na atualização dos documentos correspondentes
  (spec, plano, tarefas).
- A Inteligência Artificial atua como assistente na análise, especificação, implementação e
  testes; as decisões finais e a aprovação das especificações cabem ao desenvolvedor.

**Justificativa**: a especificação é a fonte da verdade do projeto e o objeto central de estudo.

### III. Arquitetura Cliente-Servidor em Camadas

- A aplicação DEVE adotar arquitetura cliente-servidor, com frontend e backend independentes
  (projetos, builds e execução separados).
- A comunicação entre frontend e backend DEVE ocorrer exclusivamente por meio de uma API REST.
- O backend DEVE ser organizado em camadas: `controller` (HTTP), `service` (regras de negócio) e
  `repository` (persistência).
- As regras de negócio DEVEM residir na camada de serviços; controllers e repositories NÃO DEVEM
  conter regras de negócio.

**Justificativa**: separação de responsabilidades facilita testes, evolução independente e
compreensão da arquitetura.

### IV. Qualidade de Código e Testes Automatizados

- O código DEVE seguir as convenções e boas práticas da linguagem utilizada (Java, JavaScript/
  TypeScript).
- Nomes de classes, métodos, variáveis e componentes DEVEM ser claros e representativos.
- Duplicações de código DEVEM ser evitadas e as responsabilidades DEVEM ser distribuídas
  adequadamente.
- Toda nova funcionalidade DEVE ser acompanhada de testes automatizados:
  - regras de negócio (camada de serviços) DEVEM possuir testes unitários (JUnit e Mockito);
  - endpoints da API DEVEM possuir testes de integração;
  - cenários de sucesso e de erro DEVEM ser testados.

**Justificativa**: testes automatizados garantem que as especificações foram atendidas e
protegem contra regressões durante a evolução incremental.

### V. Segurança e Integridade dos Dados

- Todos os dados DEVEM ser validados no backend (Bean Validation e regras de serviço),
  independentemente das validações do frontend.
- O sistema DEVE impedir o registro de movimentações com valores inválidos.
- A API DEVE retornar códigos HTTP adequados a cada operação (ex.: 200, 201, 204, 400, 404, 500).
- Os erros DEVEM ser tratados de forma padronizada, com um formato de resposta de erro único na
  API.
- As operações de persistência DEVEM preservar a integridade dos dados (transações e
  restrições no banco de dados).

**Justificativa**: dados financeiros inconsistentes invalidam saldos e relatórios.

### VI. Experiência do Usuário e Padrões Brasileiros

- A interface DEVE ser responsiva.
- Os formulários DEVEM apresentar mensagens de validação claras.
- Valores monetários DEVEM ser exibidos no padrão brasileiro (R$, ex.: `R$ 1.234,56`).
- Datas DEVEM ser exibidas no formato DD/MM/AAAA.
- O dashboard DEVE destacar saldo, receitas e despesas do período selecionado.

**Justificativa**: a aplicação é voltada a usuários brasileiros e deve ser compreendida sem
esforço.

### VII. Evolução Incremental

- O desenvolvimento DEVE ocorrer em pequenas entregas funcionais.
- A primeira versão DEVE contemplar o cadastro e o gerenciamento de movimentações financeiras e
  categorias.
- Funcionalidades adicionais DEVEM ser incorporadas somente após a validação da versão anterior.

**Justificativa**: entregas pequenas e validadas reduzem riscos e favorecem o aprendizado
iterativo.

## Stack Tecnológica e Restrições do Projeto

### Stack Tecnológica

**Backend**: Java 21 ou superior; Spring Boot 4; Spring Web (API REST); Spring Data JPA
(persistência); Bean Validation (validação); PostgreSQL (banco de dados).

**Frontend**: React; JavaScript ou TypeScript; React Router (navegação); Axios (comunicação com a
API REST).

**Ferramentas**: Git (controle de versão); GitHub (hospedagem do código); GitHub Spec Kit
(desenvolvimento orientado por especificações); JUnit e Mockito (testes do backend).

A substituição de qualquer item da stack DEVE ser tratada como emenda a esta Constituição.

### Restrições do Projeto

Estão fora do escopo do projeto:

- integração com instituições bancárias;
- importação automática de extratos;
- integração com sistemas de pagamento;
- inteligência artificial para classificação automática de despesas (na primeira versão);
- controle de investimentos.

## Domínio, Requisitos Gerais e Regras de Negócio

### Requisitos Gerais do Sistema

A aplicação DEVE permitir:

- registrar receitas financeiras;
- registrar despesas financeiras;
- classificar movimentações por categorias;
- consultar movimentações financeiras;
- editar e excluir movimentações;
- consultar o saldo financeiro;
- visualizar receitas e despesas por período;
- consultar relatórios e indicadores financeiros mensais.

### Regras de Negócio Fundamentais

- Toda movimentação DEVE possuir descrição, valor, data e tipo.
- O tipo de movimentação DEVE ser `RECEITA` ou `DESPESA`.
- O valor de uma movimentação DEVE ser sempre positivo (maior que zero).
- Toda movimentação DEVE estar associada a uma categoria.
- Uma categoria DEVE possuir uma identificação e uma descrição.
- O saldo financeiro é calculado como: total de receitas − total de despesas.
- Os relatórios DEVEM considerar o período informado pelo usuário.
- A exclusão de uma movimentação DEVE refletir automaticamente nos indicadores financeiros
  (saldos e relatórios não podem manter valores obsoletos).

## Governança

- Esta Constituição prevalece sobre quaisquer outras práticas do projeto. Planos
  (`/speckit-plan`) DEVEM incluir uma verificação de conformidade com seus princípios.
- **Critérios de Conformidade** — toda funcionalidade desenvolvida DEVE:
  - estar associada a uma especificação aprovada;
  - respeitar os princípios desta Constituição;
  - possuir critérios de aceitação verificáveis;
  - possuir testes automatizados compatíveis com sua complexidade;
  - estar documentada quando introduzir decisões arquiteturais relevantes.
- **Emendas**: qualquer alteração dos princípios DEVE ser explicitamente justificada e
  documentada neste arquivo, com atualização da versão e da data de última emenda.
- **Versionamento** (semântico):
  - MAJOR — remoção ou redefinição incompatível de princípios ou regras de governança;
  - MINOR — novo princípio/seção ou ampliação material de orientações;
  - PATCH — esclarecimentos, ajustes de redação e correções sem efeito semântico.
- **Revisão de conformidade**: a cada entrega incremental, a especificação, o plano e o código
  DEVEM ser revisados quanto à aderência a esta Constituição; desvios DEVEM ser justificados na
  seção de rastreamento de complexidade do plano ou corrigidos.

**Version**: 1.0.0 | **Ratified**: 2026-12-01 | **Last Amended**: 2026-12-01
