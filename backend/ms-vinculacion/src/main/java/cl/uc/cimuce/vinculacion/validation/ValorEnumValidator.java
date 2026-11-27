package cl.uc.cimuce.vinculacion.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

public class ValorEnumValidator implements ConstraintValidator<ValorEnum, String> {

    private String permitidos;
    private Set<String> nombres;

    @Override
    public void initialize(ValorEnum anotacion) {
        nombres = Arrays.stream(anotacion.enumClass().getEnumConstants())
                .map(Enum::name)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        permitidos = String.join(", ", nombres);
    }

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext contexto) {
        if (valor == null || nombres.contains(valor)) {
            return true; // la obligatoriedad la controla @NotBlank
        }
        contexto.disableDefaultConstraintViolation();
        contexto.buildConstraintViolationWithTemplate("debe ser uno de: " + permitidos)
                .addConstraintViolation();
        return false;
    }
}
