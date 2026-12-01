/** Problem Details (RFC 9457) retornado pela API. */
export interface ErroCampo {
  campo: string
  mensagem: string
}

export interface Problema {
  status: number
  title: string
  detail: string
  codigo: string
  erros?: ErroCampo[]
}
