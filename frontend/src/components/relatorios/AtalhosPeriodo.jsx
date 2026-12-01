import { esteAno, esteMes, mesAnterior, ultimos3Meses } from '../../utils/periodos'

const ATALHOS = [
  { rotulo: 'Este mês', calcular: esteMes },
  { rotulo: 'Mês anterior', calcular: mesAnterior },
  { rotulo: 'Últimos 3 meses', calcular: ultimos3Meses },
  { rotulo: 'Este ano', calcular: esteAno },
]

/** Atalhos que preenchem as datas do período (FR-003a). */
export function AtalhosPeriodo({ onEscolher }) {
  return (
    <div className="atalhos-periodo" role="group" aria-label="Atalhos de período">
      {ATALHOS.map(({ rotulo, calcular }) => (
        <button
          key={rotulo}
          type="button"
          className="botao-secundario"
          onClick={() => onEscolher(calcular(new Date()))}
        >
          {rotulo}
        </button>
      ))}
    </div>
  )
}
