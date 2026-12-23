package br.com.tastebook.comum;

import br.com.tastebook.comum.internal.VisibleTextValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = VisibleTextValidator.class)
public @interface VisibleText {

    String message() default "não deve estar em branco";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

}
