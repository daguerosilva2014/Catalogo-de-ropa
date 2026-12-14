package com.catalogoropa.catalogo;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Valida un dato de entrada con las reglas de {@link Telefono}, para que un número inválido se informe como
 * cualquier otro campo con error (400 con el mensaje en {@code campos.telefono}). Un valor nulo se considera
 * válido: que el dato sea obligatorio lo indica {@code @NotBlank}.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = TelefonoArgentino.Validador.class)
public @interface TelefonoArgentino {

    String message() default Telefono.MENSAJE_FORMATO;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<TelefonoArgentino, String> {

        @Override
        public boolean isValid(String valor, ConstraintValidatorContext contexto) {
            return valor == null || Telefono.desde(valor).isPresent();
        }
    }
}
