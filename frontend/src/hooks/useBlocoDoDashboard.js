import { useEffect, useState } from 'react'
import { extrairProblema } from '../api/http'

/**
 * Carrega um bloco do dashboard de forma independente (FR-017): cada bloco tem seus próprios
 * estados de carregamento e erro. Recarrega sempre que `chave` muda e descarta respostas antigas.
 */
export function useBlocoDoDashboard(carregar, chave) {
  const [estado, setEstado] = useState({ chave: null, dados: null, erro: null })

  useEffect(() => {
    let ativo = true
    carregar()
      .then((dados) => {
        if (ativo) setEstado({ chave, dados, erro: null })
      })
      .catch((falha) => {
        if (ativo) setEstado({ chave, dados: null, erro: extrairProblema(falha).detail })
      })
    return () => {
      ativo = false
    }
    // `carregar` é recriada a cada render; a chave identifica quando recarregar.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [chave])

  const carregando = estado.chave !== chave
  return { dados: carregando ? null : estado.dados, carregando, erro: carregando ? null : estado.erro }
}
