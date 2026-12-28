package com.veryplace.sharing.internal.guests;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Null;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * For a rule that guests cannot use, such as a password. Without this, we would ignore it, and the guest would believe
 * that the link is protected.
 */
@Null
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Target({FIELD, METHOD, PARAMETER})
@Retention(RUNTIME)
@interface NeedsAccount {

    String message() default "needs an account";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
