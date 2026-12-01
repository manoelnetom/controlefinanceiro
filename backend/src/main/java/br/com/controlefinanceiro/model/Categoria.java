package br.com.controlefinanceiro.model;

import br.com.controlefinanceiro.util.NomeNormalizador;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "categoria")
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome", length = 100, nullable = false)
    private String nome;

    @Column(name = "nome_normalizado", length = 100, nullable = false)
    private String nomeNormalizado;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", length = 10, nullable = false, updatable = false)
    private TipoMovimentacao tipo;

    @Column(name = "descricao", length = 255)
    private String descricao;

    protected Categoria() {
    }

    public Categoria(String nome, TipoMovimentacao tipo, String descricao) {
        this.tipo = tipo;
        definirNomeEDescricao(nome, descricao);
    }

    public void alterar(String nome, String descricao) {
        definirNomeEDescricao(nome, descricao);
    }

    /** Uma categoria só é compatível com movimentações do mesmo tipo (RN05, RN06). */
    public boolean aceita(TipoMovimentacao tipoMovimentacao) {
        return this.tipo == tipoMovimentacao;
    }

    private void definirNomeEDescricao(String nome, String descricao) {
        this.nome = nome.trim();
        this.nomeNormalizado = NomeNormalizador.normalizar(nome);
        this.descricao = (descricao == null || descricao.isBlank()) ? null : descricao.trim();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getNomeNormalizado() {
        return nomeNormalizado;
    }

    public TipoMovimentacao getTipo() {
        return tipo;
    }

    public String getDescricao() {
        return descricao;
    }
}
