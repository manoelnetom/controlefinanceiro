import { formatarMoeda, formatarPercentual } from '../../utils/formatadores'

function descricaoDoGrafico(titulo, categorias) {
  return `${titulo}: ${categorias.map((c) => `${c.nome} ${formatarMoeda(c.valor)} (${formatarPercentual(c.percentual)})`).join('; ')}`
}

function SecaoDoTipo({ titulo, vazio, categorias, classeBarra, onSelecionarCategoria }) {
  return (
    <section className="secao-categorias" aria-label={titulo}>
      <h3>{titulo}</h3>
      {categorias.length === 0 ? (
        <p>{vazio}</p>
      ) : (
        <>
          <div className="composicao" role="img" aria-label={descricaoDoGrafico(titulo, categorias)}>
            {categorias.map((categoria) => (
              <div key={categoria.categoriaId} className="item-composicao" aria-hidden="true">
                <span className="linha-composicao">
                  <span className="nome-composicao">{categoria.nome}</span>
                  <span className="valor-composicao">{formatarPercentual(categoria.percentual)}</span>
                </span>
                <span className="trilho-barra">
                  <span className={`barra-composicao ${classeBarra}`} style={{ width: `${categoria.percentual}%` }} />
                </span>
              </div>
            ))}
          </div>
          <div className="tabela-rolavel">
            <table className="tabela-dados" aria-label={`Tabela de ${titulo.toLowerCase()}`}>
              <thead>
                <tr>
                  <th scope="col">Categoria</th>
                  <th scope="col" className="numero">
                    Valor
                  </th>
                  <th scope="col" className="numero">
                    Qtd.
                  </th>
                  <th scope="col" className="numero">
                    %
                  </th>
                </tr>
              </thead>
              <tbody>
                {categorias.map((categoria) => (
                  <tr key={categoria.categoriaId}>
                    <th scope="row">
                      <button
                        type="button"
                        className="botao-link"
                        title="Ver as movimentações desta categoria"
                        onClick={() => onSelecionarCategoria(categoria.categoriaId)}
                      >
                        {categoria.nome}
                      </button>
                    </th>
                    <td className="numero">{formatarMoeda(categoria.valor)}</td>
                    <td className="numero">{categoria.quantidade}</td>
                    <td className="numero">{formatarPercentual(categoria.percentual)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}
    </section>
  )
}

/**
 * Despesas e receitas por categoria (RF03, RF04): todas as categorias, em ordem decrescente, com
 * barras e tabela de valores exatos (FR-023). Escolher uma categoria filtra o detalhamento (FR-010).
 */
export function CategoriasRelatorio({ categorias, tipo, onSelecionarCategoria }) {
  return (
    <div className="categorias-relatorio">
      {tipo !== 'RECEITA' && (
        <SecaoDoTipo
          titulo="Despesas"
          vazio="Nenhuma despesa no período."
          categorias={categorias.despesas}
          classeBarra="barra-composicao-despesa"
          onSelecionarCategoria={onSelecionarCategoria}
        />
      )}
      {tipo !== 'DESPESA' && (
        <SecaoDoTipo
          titulo="Receitas"
          vazio="Nenhuma receita no período."
          categorias={categorias.receitas}
          classeBarra="barra-composicao-receita"
          onSelecionarCategoria={onSelecionarCategoria}
        />
      )}
    </div>
  )
}
