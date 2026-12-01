/** Nome do arquivo do cabeçalho Content-Disposition (`filename="…"`), ou o nome padrão. */
export function nomeDoArquivo(contentDisposition, nomePadrao) {
  const encontrado = /filename="?([^";]+)"?/i.exec(contentDisposition ?? '')
  return encontrado ? encontrado[1] : nomePadrao
}

/** Salva um arquivo recebido da API no computador do usuário (exportações — 004). */
export function salvarArquivo(blob, nomePadrao, contentDisposition) {
  const nome = nomeDoArquivo(contentDisposition, nomePadrao)
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = nome
  document.body.appendChild(link)
  link.click()
  link.remove()
  URL.revokeObjectURL(url)
  return nome
}
