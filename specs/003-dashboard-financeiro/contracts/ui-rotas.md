# Contrato de UI: Dashboard

**Feature**: `003-dashboard-financeiro` | Consome: [dashboard-api.yaml](./dashboard-api.yaml) e
`GET /api/movimentacoes?dataInicio&dataFim&limite=5` (002)

## Rotas

| Rota | Tela |
|---|---|
| `/` | redireciona para `/dashboard` (antes: `/movimentacoes`) |
| `/dashboard?mes=AAAA-MM` | Dashboard do mês; sem `mes` ou `mes` inválido → mês corrente |
| `/movimentacoes…`, `/categorias…` | telas existentes, inalteradas |

Navegação (`Layout`): **Dashboard | Movimentações | Categorias**, item ativo destacado.

## Estrutura da página (de cima para baixo)

1. **Cabeçalho do período**: título "Dashboard", mês por extenso ("novembro de 2026"), botões
   "‹ Mês anterior", "Próximo mês ›", "Mês atual" (desabilitado no mês corrente) e seletores de
   **mês** (janeiro…dezembro) e **ano**. Toda troca atualiza `?mes=` e recarrega os 4 blocos.
2. **Indicadores do mês** (3 cartões): Receitas, Despesas, Saldo em `R$`; abaixo de cada valor, a
   comparação com o mês anterior:
   - receitas/despesas: seta ▲/▼ + percentual (`+25,0%`) + texto "em relação a outubro" e
     classe/rótulo **favorável** ou **desfavorável**; sem base → "sem base de comparação";
   - saldo: diferença em reais (`+R$ 490,35` / `-R$ 120,00`) com o mesmo tratamento;
   - saldo negativo: `-R$ …` com classe `saldo-negativo` e texto "Saldo negativo".
   - Mês vazio: R$ 0,00 nos três e mensagem "Nenhuma movimentação em novembro de 2026." com
     link "Registrar movimentação" (`/movimentacoes/nova`).
3. **Evolução dos últimos 6 meses**: gráfico de colunas agrupadas (receitas e despesas por mês,
   cores **e** legenda com rótulos), só com os nomes dos meses — `role="img"` com `aria-label`
   ("Evolução de junho a novembro de 2026"); abaixo, **tabela sempre visível** (Mês, Receitas,
   Despesas, Saldo) com os valores exatos, rolando dentro do bloco se os valores forem muito
   grandes. Em telas < 768 px, só a tabela. *(Ajustado na T056: rótulos de valor dentro do gráfico
   se sobrepunham com valores grandes, e o FR-011 exige valores exatos.)*
4. **Despesas por categoria**: barras horizontais com nome, valor (`R$`) e percentual (`77,4%`),
   em ordem decrescente; cada categoria é um link para
   `/movimentacoes?categoriaId={id}&dataInicio={1º dia}&dataFim={último dia}` (FR-008); "Outras
   (N categorias)" sem link. Sem despesas → "Nenhuma despesa em novembro de 2026.".
5. **Últimas movimentações**: até 5 itens com `MovimentacaoLista` em modo `somenteLeitura` (data,
   descrição, categoria, badge e valor com sinal `+`/`-`); link "Ver todas" para
   `/movimentacoes?dataInicio=…&dataFim=…`.

## Estados

- Cada bloco carrega e falha **independentemente** (FR-017): "Carregando…" próprio; erro com o
  `detail` da API em `role="alert"` dentro do bloco, sem esconder os outros blocos.
- Sem cache: abrir a página ou trocar o mês sempre busca dados novos (FR-015).

## Responsividade e acessibilidade

- 360 px: cartões empilhados, indicadores visíveis sem rolar (SC-001), gráfico de evolução
  substituído pela tabela, barras de categoria em largura total.
- ≥ 768 px: cartões em 3 colunas; gráficos visíveis.
- Distinções nunca só por cor: ▲/▼, sinais `+`/`-`, rótulos "favorável"/"desfavorável",
  "Receitas"/"Despesas" na legenda (FR-012).
- Formatos: `R$ 1.234,56`, `-R$ 1.234,56`, `25,0%`, `DD/MM/AAAA`, meses por extenso (FR-011).
