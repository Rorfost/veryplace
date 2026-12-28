package com.veryplace.common;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;

/** The length rules for a new password. Use it everywhere a user chooses one. */
@Constraint(validatedBy = ValidPassword.Validator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPassword {

    int MIN_CHARACTERS = 6;

    /** The hashing method, bcrypt, cannot use more. Most letters need 1 byte, but Hindi letters need 3. */
    int MAX_BYTES = 72;

    /** True when the user can leave the password out. An empty text is still an error. */
    boolean optional() default false;

    String message() default "must have at least " + MIN_CHARACTERS + " characters";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<ValidPassword, String> {

        private boolean isOptional;

        @Override
        public void initialize(ValidPassword rule) {
            isOptional = rule.optional();
        }

        @Override
        public boolean isValid(String password, ConstraintValidatorContext context) {
            if (password == null) {
                return isOptional;
            }

            if (password.codePointCount(0, password.length()) < MIN_CHARACTERS) {
                return false;
            }

            if (password.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES) {
                return true;
            }

            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate("is too long").addConstraintViolation();

            return false;
        }
    }
}
