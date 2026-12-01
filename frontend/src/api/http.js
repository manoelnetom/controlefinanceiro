import axios from 'axios'

export const http = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? 'http://localhost:8080',
  headers: { 'Content-Type': 'application/json' },
})

const PROBLEMA_CONEXAO = {
  status: 0,
  title: 'Falha de comunicação',
  detail: 'Não foi possível conectar ao servidor.',
  codigo: 'ERRO_CONEXAO',
}

function ehProblema(dados) {
  return typeof dados === 'object' && dados !== null && 'detail' in dados && 'status' in dados
}

/** Extrai o Problem Details de um erro do Axios, ou um problema genérico de conexão. */
export function extrairProblema(erro) {
  if (axios.isAxiosError(erro) && ehProblema(erro.response?.data)) {
    return erro.response.data
  }
  return PROBLEMA_CONEXAO
}
