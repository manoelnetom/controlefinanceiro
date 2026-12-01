import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { nomeDoArquivo, salvarArquivo } from '../utils/download'

describe('download de exportações', () => {
  beforeEach(() => {
    URL.createObjectURL = vi.fn(() => 'blob:relatorio')
    URL.revokeObjectURL = vi.fn()
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('usa o nome do Content-Disposition', () => {
    expect(nomeDoArquivo('attachment; filename="relatorio-resumo-2026-11-01_2026-11-30.csv"', 'x.csv')).toBe(
      'relatorio-resumo-2026-11-01_2026-11-30.csv',
    )
    expect(nomeDoArquivo(undefined, 'padrao.pdf')).toBe('padrao.pdf')
  })

  it('clica num link temporário e libera a URL', () => {
    const clique = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    const nome = salvarArquivo(new Blob(['x']), 'padrao.pdf', 'attachment; filename="relatorio.pdf"')

    expect(nome).toBe('relatorio.pdf')
    expect(clique).toHaveBeenCalledTimes(1)
    expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:relatorio')
    expect(document.querySelector('a[download]')).toBeNull()
  })
})
