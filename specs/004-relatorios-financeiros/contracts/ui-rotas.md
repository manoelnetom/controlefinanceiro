# Contrato de UI: Relatórios

**Feature**: `004-relatorios-financeiros` | Consome: [relatorios-api.yaml](./relatorios-api.yaml) e
`GET /api/categorias` (001)

## Rota e estado na URL

`/relatorios?dataInicio=2026-11-01&dataFim=2026-11-30&tipo=DESPESA&categoriaId=2&referenciaInicio=2026-10-02&referenciaFim=2026-10-31&pagina=0`

- Sem `dataInicio`/`dataFim`: mês corrente (FR-003), sem reescrever a URL.
- `referenciaInicio`/`referenciaFim` só entram na URL quando o usuário edita a referência; sem
  eles, a API sugere sempre o mesmo período anterior de mesma duração, então recarregar ou
  compartilhar o endereço reproduz a mesma comparação (FR-021).
- Mudar o período analisado (datas ou atalhos) remove `referenciaInicio`, `referenciaFim` e
  `pagina` da URL: a referência volta a ser a sugestão para o novo período. Mudar tipo ou
  categoria mantém a referência escolhida e volta para a primeira página.
- Combinação tipo × categoria incompatível vinda da URL: a API devolve vazio (sem erro) e cada
  seção mostra sua mensagem de vazio.
- Navegação principal: **Dashboard | Movimentações | Categorias | Relatórios**.
- Dashboard: link "Ver relatório do mês" → `/relatorios?dataInicio=<1º dia>&dataFim=<último dia>`.

## Estrutura da página

1. **Filtros**: "De" e "Até" (`<input type="date">`), atalhos "Este mês", "Mês anterior",
   "Últimos 3 meses", "Este ano" (preenchem as datas — FR-003a), Tipo (Todos/Receitas/Despesas),
   Categoria (todas, ou só as do tipo escolhido). Mudanças atualizam a URL e recarregam as seções;
   `pagina` volta para 0.
2. **Exportação**: botão "Exportar PDF"; "Exportar CSV" com seleção da seção (Resumo, Por
   categoria, Movimentações). Durante o download o botão fica desabilitado ("Gerando…"); erro →
   mensagem com o `detail`.
3. **Resumo** (5 cartões): Receitas, Despesas, Saldo (negativo com cor + "Saldo negativo"),
   Quantidade de receitas, Quantidade de despesas. Com filtro de tipo, os cartões do outro tipo
   não aparecem. Período vazio → "Nenhuma movimentação no período.".
4. **Por categoria**: duas seções (Despesas, Receitas) — barras horizontais com nome, `R$`,
   quantidade e `%`, em ordem decrescente, mais tabela equivalente; clicar numa categoria filtra
   o detalhamento por ela (atualiza `categoriaId` na URL). Seção sem dados → "Nenhuma despesa no
   período." / "Nenhuma receita no período.".
5. **Comparação**: datas do período de referência (preenchidas com a sugestão devolvida pela API,
   editáveis), gráfico de colunas agrupadas (analisado × referência) para receitas, despesas e
   saldo, e tabela com valores de cada período, diferença (`+R$ 490,35`) e variação (`+13,0%` ou
   "sem base de comparação").
6. **Detalhamento**: `MovimentacaoLista` em modo somente leitura, 50 por página, "Página N de M ·
   T movimentações", botões anterior/próxima.

## Estados, acessibilidade e responsividade

- Cada seção carrega/falha de forma independente (padrão do Dashboard), com mensagem de erro
  (o `detail` da API) dentro do próprio bloco.
- Gráficos com `role="img"` + `aria-label` e tabela de valores exatos sempre visível.
- Distinções por cor **e** rótulo/sinal; `R$`, `DD/MM/AAAA`, percentuais com vírgula.
- Sem rolagem horizontal da página a partir de 360 px (tabelas largas rolam dentro do bloco).
