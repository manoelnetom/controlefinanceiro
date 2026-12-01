package br.com.controlefinanceiro.dto;

import java.math.BigDecimal;

/** Projeção da consulta agregada do resumo financeiro (research R6). */
public record TotaisPeriodo(BigDecimal receitas, BigDecimal despesas) {
}
