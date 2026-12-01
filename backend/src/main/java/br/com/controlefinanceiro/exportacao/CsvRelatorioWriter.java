package br.com.controlefinanceiro.exportacao;

import static br.com.controlefinanceiro.exportacao.FormatoBrasileiro.numeroCsv;

import br.com.controlefinanceiro.dto.CategoriaRelatorio;
import br.com.controlefinanceiro.dto.CategoriasRelatorioResponse;
import br.com.controlefinanceiro.dto.MovimentacaoResponse;
import br.com.controlefinanceiro.dto.ResumoRelatorioResponse;
import br.com.controlefinanceiro.dto.SecaoCsv;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * CSV pt-BR de uma seção (research R7): UTF-8 com BOM, separador ";", vírgula decimal, CRLF,
 * datas DD/MM/AAAA e campos com separador, aspas, quebra de linha ou espaços nas pontas entre aspas.
 */
@Component
public class CsvRelatorioWriter {

    private static final byte[] BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
    private static final String SEPARADOR = ";";
    private static final String FIM_DE_LINHA = "\r\n";

    public byte[] escrever(SecaoCsv secao, DadosRelatorio dados) {
        return switch (secao) {
            case RESUMO -> resumo(dados.resumo(), dados.descricaoFiltros(), dados.geradoEm());
            case CATEGORIAS -> categorias(dados.categorias());
            case MOVIMENTACOES -> movimentacoes(dados.movimentacoes());
        };
    }

    byte[] resumo(ResumoRelatorioResponse resumo, String descricaoFiltros, LocalDateTime geradoEm) {
        Tabela tabela = new Tabela("Indicador", "Valor");
        tabela.linha("Período", FormatoBrasileiro.periodo(resumo.dataInicio(), resumo.dataFim()));
        tabela.linha("Filtros", descricaoFiltros);
        tabela.linha("Gerado em", FormatoBrasileiro.dataHora(geradoEm));
        tabela.linha("Total de receitas", numeroCsv(resumo.totalReceitas()));
        tabela.linha("Total de despesas", numeroCsv(resumo.totalDespesas()));
        tabela.linha("Saldo", numeroCsv(resumo.saldo()));
        tabela.linha("Quantidade de receitas", String.valueOf(resumo.quantidadeReceitas()));
        tabela.linha("Quantidade de despesas", String.valueOf(resumo.quantidadeDespesas()));
        return tabela.bytes();
    }

    byte[] categorias(CategoriasRelatorioResponse categorias) {
        Tabela tabela = new Tabela("Tipo", "Categoria", "Valor", "Quantidade", "Percentual");
        adicionar(tabela, TipoMovimentacao.DESPESA, categorias.despesas());
        adicionar(tabela, TipoMovimentacao.RECEITA, categorias.receitas());
        return tabela.bytes();
    }

    byte[] movimentacoes(List<MovimentacaoResponse> movimentacoes) {
        Tabela tabela = new Tabela("Data", "Descrição", "Categoria", "Tipo", "Valor");
        movimentacoes.forEach(m -> tabela.linha(FormatoBrasileiro.data(m.data()), m.descricao(), m.categoriaNome(),
                FormatoBrasileiro.tipo(m.tipo()), numeroCsv(m.valor())));
        return tabela.bytes();
    }

    private static void adicionar(Tabela tabela, TipoMovimentacao tipo, List<CategoriaRelatorio> categorias) {
        categorias.forEach(c -> tabela.linha(FormatoBrasileiro.tipo(tipo), c.nome(), numeroCsv(c.valor()),
                String.valueOf(c.quantidade()), FormatoBrasileiro.percentual(c.percentual())));
    }

    static String campo(String valor) {
        String texto = valor == null ? "" : valor;
        boolean protegido = texto.contains(SEPARADOR) || texto.contains("\"") || texto.contains("\n")
                || texto.contains("\r") || !texto.equals(texto.strip());
        return protegido ? "\"" + texto.replace("\"", "\"\"") + "\"" : texto;
    }

    private static final class Tabela {

        private final StringBuilder conteudo = new StringBuilder();

        Tabela(String... cabecalho) {
            linha(cabecalho);
        }

        void linha(String... campos) {
            for (int i = 0; i < campos.length; i++) {
                if (i > 0) {
                    conteudo.append(SEPARADOR);
                }
                conteudo.append(campo(campos[i]));
            }
            conteudo.append(FIM_DE_LINHA);
        }

        byte[] bytes() {
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            saida.writeBytes(BOM);
            saida.writeBytes(conteudo.toString().getBytes(StandardCharsets.UTF_8));
            return saida.toByteArray();
        }
    }
}
