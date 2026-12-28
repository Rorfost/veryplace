package com.veryplace.common;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Works through things that are due, such as files to delete or reminders to send.
 *
 * <p>It does one thing after the other, and an error does not stop the rest. After an error, the thing waits before its
 * next try: 5 minutes, 15 minutes, one hour, 6 hours, and then one day each time. When several copies of the backend
 * run, only one of them gets each thing.
 */
public interface DueWork {

    /**
     * Call it from a job that runs again and again, and never inside a transaction.
     *
     * @param job a fixed name for this work, such as "delete-old-files"
     * @param dueIds everything that is due now, the oldest first. It may hold things that still wait for their next try
     * @param work does one thing, in less than 5 minutes. It must look first if the thing is still due, because another
     *     copy may have done it a moment ago. After a crash, the same thing can come a second time
     */
    void run(String job, List<UUID> dueIds, Consumer<UUID> work);
}
