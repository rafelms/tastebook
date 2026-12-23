package br.com.tastebook.comum;

import br.com.tastebook.comum.internal.SafeTextValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = SafeTextValidator.class)
public @interface SafeText {

    boolean multiline() default false;

    String message() default "não aceita caracteres de controle ou que invertem a ordem do texto";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

}
