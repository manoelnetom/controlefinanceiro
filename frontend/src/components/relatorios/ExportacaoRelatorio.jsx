import { useState } from 'react'
import { extrairProblema } from '../../api/http'
import { relatorioApi } from '../../api/relatorioApi'
import { salvarArquivo } from '../../utils/download'
import { Mensagem } from '../Mensagem'

/**
 * Exportação do relatório exibido (RF07): PDF completo e CSV da seção escolhida, sempre com os
 * filtros da tela (RN10). O arquivo é gerado no backend com os mesmos valores (critério 10).
 */
export function ExportacaoRelatorio({ filtros, referencia }) {
  const [secao, setSecao] = useState('resumo')
  const [gerando, setGerando] = useState(null)
  const [erro, setErro] = useState(null)

  async function exportar(formato) {
    setGerando(formato)
    setErro(null)
    try {
      const { blob, contentDisposition } = await relatorioApi.exportar(formato, filtros, {
        secao,
        ...(referencia ?? {}),
      })
      salvarArquivo(blob, formato === 'pdf' ? 'relatorio.pdf' : `relatorio-${secao}.csv`, contentDisposition)
    } catch (falha) {
      setErro(extrairProblema(falha).detail)
    } finally {
      setGerando(null)
    }
  }

  return (
    <section className="exportacao" aria-label="Exportar relatório">
      <button type="button" disabled={gerando !== null} onClick={() => exportar('pdf')}>
        {gerando === 'pdf' ? 'Gerando…' : 'Exportar PDF'}
      </button>
      <div className="campo campo-secao">
        <label htmlFor="secao-csv">Seção do CSV</label>
        <select id="secao-csv" value={secao} onChange={(e) => setSecao(e.target.value)}>
          <option value="resumo">Resumo</option>
          <option value="categorias">Por categoria</option>
          <option value="movimentacoes">Movimentações</option>
        </select>
      </div>
      <button type="button" className="botao-secundario" disabled={gerando !== null} onClick={() => exportar('csv')}>
        {gerando === 'csv' ? 'Gerando…' : 'Exportar CSV'}
      </button>
      {erro && <Mensagem tipo="erro">{erro}</Mensagem>}
    </section>
  )
}
