package com.veryplace.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Runs a method again and again, such as one that deletes old files. The first time is one minute after the start.
 *
 * <p>The admin sees when it ran, and can start it. It runs in every copy of the backend, so it must do no harm when two
 * copies run it at the same time.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface BackgroundJob {

    /**
     * The name of the job, such as "delete-old-files". The database remembers it, so never change an old one. The
     * website has a text for each name.
     */
    String value();

    /** How long the job rests after each run. */
    int everyMinutes() default 60;
}
