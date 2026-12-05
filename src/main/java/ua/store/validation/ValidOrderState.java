package ua.store.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = ValidOrderStateValidator.class)
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidOrderState {

    String message() default "Оплачене, відправлене або доставлене замовлення повинно мати суму більшу за 0";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
