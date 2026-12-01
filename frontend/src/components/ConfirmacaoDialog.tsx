import { useEffect, useId, useRef } from 'react'

interface ConfirmacaoDialogProps {
  titulo: string
  mensagem: string
  onConfirmar: () => void
  onCancelar: () => void
  processando?: boolean
}

export function ConfirmacaoDialog({ titulo, mensagem, onConfirmar, onCancelar, processando = false }: ConfirmacaoDialogProps) {
  const id = useId()
  const botaoCancelar = useRef<HTMLButtonElement>(null)

  useEffect(() => {
    botaoCancelar.current?.focus()
    const fecharComEsc = (evento: KeyboardEvent) => {
      if (evento.key === 'Escape') onCancelar()
    }
    document.addEventListener('keydown', fecharComEsc)
    return () => document.removeEventListener('keydown', fecharComEsc)
  }, [onCancelar])

  return (
    <div className="fundo-dialogo">
      <div
        className="dialogo"
        role="dialog"
        aria-modal="true"
        aria-labelledby={`${id}-titulo`}
        aria-describedby={`${id}-mensagem`}
      >
        <h2 id={`${id}-titulo`}>{titulo}</h2>
        <p id={`${id}-mensagem`}>{mensagem}</p>
        <div className="acoes">
          <button type="button" className="botao-secundario" ref={botaoCancelar} onClick={onCancelar}>
            Cancelar
          </button>
          <button type="button" className="botao-perigo" onClick={onConfirmar} disabled={processando}>
            Confirmar
          </button>
        </div>
      </div>
    </div>
  )
}
