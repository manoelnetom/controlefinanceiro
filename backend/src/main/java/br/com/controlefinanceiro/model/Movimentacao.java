package br.com.controlefinanceiro.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Movimentação financeira (receita ou despesa), sempre vinculada a uma categoria do mesmo tipo.
 * Criada como estrutura mínima na funcionalidade 001 e completada na 002.
 */
@Entity
@Table(name = "movimentacao")
public class Movimentacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "descricao", length = 255, nullable = false)
    private String descricao;

    @Column(name = "valor", precision = 15, scale = 2, nullable = false)
    private BigDecimal valor;

    @Column(name = "data", nullable = false)
    private LocalDate data;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", length = 10, nullable = false)
    private TipoMovimentacao tipo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    protected Movimentacao() {
    }

    public Movimentacao(String descricao, BigDecimal valor, LocalDate data,
                        TipoMovimentacao tipo, Categoria categoria) {
        definirDados(descricao, valor, data, tipo, categoria);
    }

    /** RF04: substitui todos os dados. As regras (categoria existente e compatível) ficam no serviço. */
    public void alterar(String descricao, BigDecimal valor, LocalDate data,
                        TipoMovimentacao tipo, Categoria categoria) {
        definirDados(descricao, valor, data, tipo, categoria);
    }

    private void definirDados(String descricao, BigDecimal valor, LocalDate data,
                              TipoMovimentacao tipo, Categoria categoria) {
        this.descricao = descricao.trim();
        this.valor = valor;
        this.data = data;
        this.tipo = tipo;
        this.categoria = categoria;
    }

    public Long getId() {
        return id;
    }

    public String getDescricao() {
        return descricao;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public LocalDate getData() {
        return data;
    }

    public TipoMovimentacao getTipo() {
        return tipo;
    }

    public Categoria getCategoria() {
        return categoria;
    }
}
