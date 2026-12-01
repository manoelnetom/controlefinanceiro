import { Mensagem } from './Mensagem'

/** Seção com título, carregamento e erro próprios — cada bloco falha de forma independente (003/004). */
export function Bloco({ titulo, bloco, children, className = '' }) {
  return (
    <section className={`bloco-dashboard ${className}`.trim()} aria-label={titulo}>
      <h2>{titulo}</h2>
      {bloco.erro ? (
        <Mensagem tipo="erro">{bloco.erro}</Mensagem>
      ) : bloco.carregando || !bloco.dados ? (
        <p>Carregando...</p>
      ) : (
        children(bloco.dados)
      )}
    </section>
  )
}
