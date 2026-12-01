import { beforeEach, describe, expect, it, vi } from 'vitest'
import { extrairProblema, http } from '../api/http'
import { relatorioApi } from '../api/relatorioApi'
import { erroDaApi } from './utilitarios'

const FILTROS = { dataInicio: '2026-11-01', dataFim: '2026-11-30', tipo: '', categoriaId: '4' }

describe('relatorioApi.exportar', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
  })

  it('CSV envia a seção e omite filtros vazios', async () => {
    const blob = new Blob(['csv'])
    const get = vi.spyOn(http, 'get').mockResolvedValue({
      data: blob,
      headers: { 'content-disposition': 'attachment; filename="relatorio-resumo-2026-11-01_2026-11-30.csv"' },
    })

    const resultado = await relatorioApi.exportar('csv', FILTROS, { secao: 'resumo', referenciaInicio: '2026-10-02' })

    expect(get).toHaveBeenCalledWith('/api/relatorios/exportacao.csv', {
      params: { dataInicio: '2026-11-01', dataFim: '2026-11-30', categoriaId: '4', secao: 'resumo' },
      responseType: 'blob',
    })
    expect(resultado).toEqual({
      blob,
      contentDisposition: 'attachment; filename="relatorio-resumo-2026-11-01_2026-11-30.csv"',
    })
  })

  it('PDF envia o período de referência', async () => {
    const get = vi.spyOn(http, 'get').mockResolvedValue({ data: new Blob(['%PDF']), headers: {} })

    await relatorioApi.exportar('pdf', FILTROS, {
      secao: 'resumo',
      referenciaInicio: '2026-10-02',
      referenciaFim: '2026-10-31',
    })

    expect(get).toHaveBeenCalledWith('/api/relatorios/exportacao.pdf', {
      params: {
        dataInicio: '2026-11-01',
        dataFim: '2026-11-30',
        categoriaId: '4',
        referenciaInicio: '2026-10-02',
        referenciaFim: '2026-10-31',
      },
      responseType: 'blob',
    })
  })

  it('erro em Blob é convertido em Problem Details legível', async () => {
    const problema = {
      status: 400,
      title: 'Requisição inválida',
      detail: 'Seção inválida. Valores aceitos: resumo, categorias, movimentacoes.',
      codigo: 'REQUISICAO_INVALIDA',
    }
    const erro = erroDaApi(problema)
    erro.response.data = new Blob([JSON.stringify(problema)], { type: 'application/problem+json' })
    vi.spyOn(http, 'get').mockRejectedValue(erro)

    const falha = await relatorioApi.exportar('csv', FILTROS, { secao: 'graficos' }).catch((e) => e)

    expect(extrairProblema(falha).detail).toBe('Seção inválida. Valores aceitos: resumo, categorias, movimentacoes.')
  })

  it('erro sem corpo JSON continua como falha genérica', async () => {
    const erro = erroDaApi({ status: 500 })
    erro.response.data = new Blob(['<html>erro</html>'])
    vi.spyOn(http, 'get').mockRejectedValue(erro)

    const falha = await relatorioApi.exportar('pdf', FILTROS).catch((e) => e)

    expect(extrairProblema(falha).codigo).toBe('ERRO_CONEXAO')
  })
})
