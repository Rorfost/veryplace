package com.veryplace.common;

import java.util.List;

/** Every {@link BackgroundJob} of the whole app, for the module {@code admin}. */
public interface BackgroundJobs {

    /** In the order of their names. */
    List<BackgroundJobState> findAll();

    boolean exists(String name);

    /**
     * Starts the job now and does not wait for its end. It also tries everything again that failed before, without the
     * rest of the wait.
     */
    void start(String name);
}
