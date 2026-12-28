package com.veryplace.tasks.internal.web;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;

/** Refuses a typing mistake, such as the year 20226. The database cannot save every year. */
@Constraint(validatedBy = PossibleDate.Validator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@interface PossibleDate {

    int FIRST_YEAR = 2000;
    int LAST_YEAR = 2999;

    String message() default "must have a year from " + FIRST_YEAR + " to " + LAST_YEAR;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<PossibleDate, TemporalAccessor> {

        @Override
        public boolean isValid(TemporalAccessor date, ConstraintValidatorContext context) {
            if (date == null) {
                return true;
            }

            int year = date.get(ChronoField.YEAR);

            return year >= FIRST_YEAR && year <= LAST_YEAR;
        }
    }
}
