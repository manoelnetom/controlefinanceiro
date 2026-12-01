package br.com.controlefinanceiro.dto;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Limita o tamanho de um texto desconsiderando os espaços nas pontas, que são removidos antes
 * de salvar (FR-004, FR-007). Valores nulos são aceitos.
 */
@Documented
@Constraint(validatedBy = TamanhoMaximoSemEspacosValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface TamanhoMaximoSemEspacos {

    int max();

    String message();

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
