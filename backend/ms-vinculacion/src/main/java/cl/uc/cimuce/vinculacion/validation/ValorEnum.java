package cl.uc.cimuce.vinculacion.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Valida que un String corresponda al nombre de una constante del enum indicado.
 * Permite responder 400 con el campo exacto y los valores permitidos, en vez de un error de parseo JSON.
 */
@Documented
@Constraint(validatedBy = ValorEnumValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValorEnum {

    Class<? extends Enum<?>> enumClass();

    String message() default "valor no permitido";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
