package com.veryplace.account.internal.shared;

import com.veryplace.common.UserInput;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** The rules for the name of a user. Clean the text with {@link UserInput} first. */
@NotBlank
@Size(max = 100)
// Line breaks in a name could add extra lines to an email that we send.
// Written so that JavaScript understands it too, because it is part of the API contract.
@Pattern(regexp = "^[^\\x00-\\x1F\\x7F]*$", message = "must be on one line")
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidName {

    String message() default "is not valid";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
