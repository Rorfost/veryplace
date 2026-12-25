package com.veryplace.account.internal.shared;

import com.veryplace.common.UserInput;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** The rules for an email address that a user types. Clean the text with {@link UserInput} first. */
@NotNull
@Size(max = 254)
// Hibernate also accepts addresses without a dot, such as "raj@localhost", and quoted names with spaces.
@Email(regexp = "[^\\s@]+@[^\\s@]+\\.[^\\s@]+")
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidEmail {

    String message() default "is not valid";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
