package br.com.controlefinanceiro.dto;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class TamanhoMaximoSemEspacosValidator implements ConstraintValidator<TamanhoMaximoSemEspacos, String> {

    private int max;

    @Override
    public void initialize(TamanhoMaximoSemEspacos anotacao) {
        this.max = anotacao.max();
    }

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext contexto) {
        return valor == null || valor.trim().length() <= max;
    }
}
