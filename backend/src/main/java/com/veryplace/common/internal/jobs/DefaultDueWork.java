package com.veryplace.common.internal.jobs;

import com.veryplace.common.DueWork;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
class DefaultDueWork implements DueWork {

    /** Then the problem is not one thing, but for example a service that does not answer. */
    private static final int ERRORS_IN_A_ROW = 5;

    /** This many tries take more than 7 hours. A person should look at it. */
    private static final int TRIES_BEFORE_ALARM = 5;

    private final JobTries tries;

    @Override
    public void run(String job, List<UUID> dueIds, Consumer<UUID> work) {
        int errorsInARow = 0;

        for (UUID id : dueIds) {
            Optional<Integer> thisTry = tries.take(job, id);

            if (thisTry.isEmpty()) {
                continue;
            }

            if (doOne(job, id, thisTry.get(), work)) {
                errorsInARow = 0;
                continue;
            }

            errorsInARow++;

            if (errorsInARow == ERRORS_IN_A_ROW) {
                log.warn("Job {} stops after {} errors in a row. The rest waits for the next run", job, errorsInARow);
                return;
            }
        }
    }

    private boolean doOne(String job, UUID id, int thisTry, Consumer<UUID> work) {
        try {
            work.accept(id);
        } catch (RuntimeException exception) {
            tries.saveFailure(job, id);

            if (thisTry >= TRIES_BEFORE_ALARM) {
                log.error("Job {} failed again, id={}, try={}", job, id, thisTry, exception);
            } else {
                log.warn("Job {} failed, id={}, try={}", job, id, thisTry, exception);
            }

            return false;
        }

        tries.forget(job, id);

        return true;
    }
}
