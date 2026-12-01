import type { ReactNode } from 'react'

interface MensagemProps {
  tipo: 'sucesso' | 'erro'
  children: ReactNode
}

export function Mensagem({ tipo, children }: MensagemProps) {
  return (
    <div className={`mensagem mensagem-${tipo}`} role={tipo === 'erro' ? 'alert' : 'status'}>
      {children}
    </div>
  )
}
