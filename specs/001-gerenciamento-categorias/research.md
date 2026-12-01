# Research: Gerenciamento de Categorias

**Feature**: `001-gerenciamento-categorias` | **Date**: 2026-12-01

Todas as escolhas abaixo respeitam a stack fixada na Constituição (seção "Stack Tecnológica").
Não restaram itens `NEEDS CLARIFICATION` no Technical Context.

## R1 — Versões e build do backend

- **Decision**: Java 21 (LTS) como nível de linguagem (`maven.compiler.release=21`), Spring Boot
  4.1.x (implementado com 4.1.2), Maven (com Maven Wrapper `mvnw`).
- **Rationale**: Java 21 é o mínimo exigido pela Constituição e é LTS; compilar com `release 21`
  funciona com o JDK 26 instalado localmente. Maven é o build mais difundido em material didático
  de Spring e já está instalado.
- **Alternatives considered**: Gradle (menos familiar para o público didático); fixar Java 25
  (excluiria quem tem apenas JDK 21).

## R2 — Banco de dados e migrações

- **Decision**: PostgreSQL 17 executado via `docker compose`; esquema versionado com Flyway
  (`spring-boot-starter-flyway`); `spring.jpa.hibernate.ddl-auto=validate`.
- **Rationale**: o `psql` não está instalado localmente, mas o Docker está. Flyway torna o esquema
  explícito e revisável (bom para estudo) e permite declarar restrições (unique, check, FK) que
  garantem a integridade exigida pelo Princípio V.
- **Alternatives considered**: `ddl-auto=update` (esquema implícito, sem controle de restrições);
  Liquibase (mais verboso para o mesmo resultado).

## R3 — Unicidade de nome ignorando acentos, maiúsculas e espaços (FR-005)

- **Decision**: persistir uma coluna derivada `nome_normalizado`, calculada no backend
  (trim → `Normalizer.Form.NFD` → remoção de marcas diacríticas `\p{M}` → `toLowerCase(Locale.ROOT)`),
  com restrição `UNIQUE (nome_normalizado, tipo)`. O serviço consulta
  `existsByNomeNormalizadoAndTipo` (e `...AndIdNot` na alteração) para retornar mensagem clara; a
  restrição do banco cobre a condição de corrida de cadastros simultâneos.
- **Rationale**: regra testável em teste unitário puro, independente de extensões do banco. A
  extensão `unaccent` do PostgreSQL não é `IMMUTABLE`, o que complica índices únicos.
- **Alternatives considered**: `unaccent` + índice funcional (exige extensão e wrapper imutável);
  collation ICU não determinística (restrições de uso com `LIKE`/índices e menos didática).

## R4 — Formato padronizado de erros (Princípio V, RN08)

- **Decision**: respostas de erro no formato Problem Details (RFC 9457, `ProblemDetail` nativo do
  Spring), com `title`/`detail` em português e campos adicionais `codigo` (identificador estável do
  erro) e `erros` (lista campo → mensagem para falhas de validação). Tratamento centralizado em um
  `@RestControllerAdvice`.
- **Rationale**: padrão da web suportado nativamente pelo Spring; um único formato para o frontend
  exibir mensagens.
- **Alternatives considered**: DTO de erro próprio (reinventa um padrão existente).

## R5 — Códigos HTTP

- **Decision**: `201` (criação, com `Location`), `200` (consultas e alteração), `204` (exclusão),
  `400` (validação, tipo inválido, tentativa de alterar tipo), `404` (categoria inexistente), `409`
  (duplicidade e categoria em uso).
- **Rationale**: semântica HTTP usual; `409` sinaliza conflito com o estado atual dos recursos.
- **Alternatives considered**: `422` para regras de negócio (distinção pouco útil neste escopo).

## R6 — Alteração com tentativa de mudar o tipo (FR-012)

- **Decision**: `PUT /api/categorias/{id}` recebe `nome`, `descricao` e, opcionalmente, `tipo`.
  Se `tipo` vier preenchido e for diferente do atual, responde `400` com `codigo=TIPO_IMUTAVEL`;
  se for igual ou ausente, é ignorado.
- **Rationale**: cumpre a decisão da spec ("recusar com mensagem, não ignorar silenciosamente") e
  permite que o frontend reenvie o objeto completo sem erro.
- **Alternatives considered**: `PATCH` parcial (mais complexo para o escopo); ignorar o campo
  silenciosamente (contraria a spec).

## R7 — "Categoria em uso" (FR-013, FR-022)

- **Decision**: criar já a tabela `movimentacao` mínima (id, descricao, valor, data, tipo,
  categoria_id) com FK `ON DELETE RESTRICT` para `categoria`, a entidade JPA `Movimentacao` e o
  `MovimentacaoRepository.existsByCategoriaId`. O serviço consulta antes de excluir e responde
  `409` (`codigo=CATEGORIA_EM_USO`); a FK é a segunda barreira. Sem endpoints nem telas de
  movimentação nesta entrega; os testes inserem movimentações diretamente pelo repositório.
- **Rationale**: decisão de clarificação Q2; torna o critério 10 testável de ponta a ponta.
- **Alternatives considered**: interface de extensão com dados simulados (rejeitada na
  clarificação).

## R8 — Testes do backend

- **Decision**: JUnit 5 + Mockito para testes unitários do `CategoriaService` e do normalizador;
  testes de integração com `@SpringBootTest` + MockMvc contra PostgreSQL real via Testcontainers
  (`@ServiceConnection`).
- **Rationale**: a Constituição exige testes unitários de regras e de integração dos endpoints;
  usar o mesmo banco de produção valida as restrições (unique, FK, check), o que H2 não garante.
- **Alternatives considered**: H2 em memória (dialeto e restrições diferentes do PostgreSQL).

## R9 — Frontend

- **Decision**: React 19 + TypeScript, criado com Vite; React Router 8 (modo biblioteca) para as
  rotas; Axios com uma instância única (`baseURL` via `VITE_API_URL`); CSS simples com layout
  responsivo (flex/grid + media queries), sem biblioteca de componentes. Testes com Vitest + React
  Testing Library para formulário e listagem.
- **Rationale**: Vite é o caminho padrão atual para criar apps React; TypeScript dá tipos para o
  contrato da API; evitar biblioteca de UI segue o Princípio I (simplicidade). A Constituição exige
  testes para toda funcionalidade; Vitest é o executor nativo do Vite.
- **Alternatives considered**: JavaScript puro (perde a verificação de tipos do contrato);
  Material UI/Bootstrap (dependência extra desnecessária para 3 telas).

## R10 — Comunicação frontend ↔ backend em desenvolvimento

- **Decision**: backend em `http://localhost:8080`, frontend em `http://localhost:5173`; CORS
  liberado no backend apenas para a origem configurada (`app.cors.allowed-origins`).
- **Rationale**: mantém frontend e backend independentes (Princípio III), sem acoplamento por
  proxy.
- **Alternatives considered**: proxy do Vite (esconde a fronteira cliente-servidor).

## R11 — Ordenação da listagem

- **Decision**: ordenar por `nome_normalizado` e, em empate, por `nome` e `id`.
- **Rationale**: ordem alfabética coerente com a regra de comparação sem acentos ("Água" antes de
  "Banco").
- **Alternatives considered**: ordenar por `nome` (acentuadas ficariam no fim pela ordenação
  binária).

## Ajustes registrados na implementação (2026-12-01)

- Spring Boot **4.1.2** (o plano citava 4.0.x; mesma linha 4, versão estável disponível) e
  **React Router 8** (o plano citava 7; a API usada — `BrowserRouter`, `Routes`,
  `useSearchParams` — é a mesma).
- Testcontainers 2: artefatos `testcontainers-postgresql` e `testcontainers-junit-jupiter`;
  classe `org.testcontainers.postgresql.PostgreSQLContainer`.
- Mockito carregado como agente Java nos testes (`-javaagent`), pois o auto-attach é
  desaconselhado a partir do JDK 21.
- Porta do PostgreSQL no `docker-compose.yml` configurável por `POSTGRES_PORT` (padrão 5432).
- Erros gerados pelo próprio Spring (rota inexistente, método não permitido) também retornam
  Problem Details com título e mensagem em português (FR-016).

