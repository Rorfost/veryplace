package com.veryplace.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Lists our own errors that an API address can answer. The API contract shows their status, code and message.
 *
 * <p>Leave out the errors that every address has, such as a wrong field. The contract adds them by itself.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ApiErrors {

    Class<? extends ApiException>[] value();
}
