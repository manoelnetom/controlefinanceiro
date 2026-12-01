import { AxiosError, AxiosHeaders } from 'axios'
import type { Problema } from '../types/problema'

/** Simula um erro do Axios com Problem Details no corpo da resposta. */
export function erroDaApi(problema: Problema) {
  return new AxiosError('erro', 'ERR_BAD_REQUEST', undefined, undefined, {
    status: problema.status,
    statusText: '',
    headers: {},
    config: { headers: new AxiosHeaders() },
    data: problema,
  })
}
