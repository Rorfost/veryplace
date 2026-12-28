package com.veryplace.health.internal;

import com.veryplace.health.internal.ServiceHealth.ServiceName;
import com.veryplace.health.internal.ServiceHealth.Status;
import com.veryplace.storage.FileStorage;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Asks the database and the file storage a small question, both at the same time. */
@Slf4j
@Component
@EnableConfigurationProperties(HealthProperties.class)
@RequiredArgsConstructor
class ServiceChecks {

    /** Everybody can ask us, so many visitors must not become many questions. */
    private static final Duration REMEMBER_FOR = Duration.ofSeconds(30);

    private final HealthProperties settings;
    private final JdbcClient database;
    private final FileStorage storage;

    private final Executor threads = Thread::startVirtualThread;

    private ServicesHealthResponse lastAnswer;

    /** Only one visitor asks the services. All others wait for the same answer. */
    synchronized ServicesHealthResponse checkAll() {
        if (lastAnswer == null || lastAnswer.checkedAt().isBefore(Instant.now().minus(REMEMBER_FOR))) {
            lastAnswer = askAll();
        }

        return lastAnswer;
    }

    private ServicesHealthResponse askAll() {
        CompletableFuture<ServiceHealth> databaseHealth = ask(ServiceName.DATABASE, this::askDatabase);
        CompletableFuture<ServiceHealth> storageHealth = storage.isOn()
                ? ask(ServiceName.FILE_STORAGE, storage::checkConnection)
                : CompletableFuture.completedFuture(new ServiceHealth(ServiceName.FILE_STORAGE, Status.OFF, null));

        List<ServiceHealth> services = List.of(databaseHealth.join(), storageHealth.join());
        boolean isDown = services.stream().anyMatch(service -> service.status() == Status.DOWN);

        return new ServicesHealthResponse(isDown ? Status.DOWN : Status.UP, Instant.now(), services);
    }

    private void askDatabase() {
        database.sql("SELECT 1").query(Integer.class).single();
    }

    private CompletableFuture<ServiceHealth> ask(ServiceName name, Runnable question) {
        long longestWait = settings.longestWait().toMillis();

        return CompletableFuture.supplyAsync(() -> measure(name, question), threads)
                .completeOnTimeout(
                        new ServiceHealth(name, Status.DOWN, longestWait), longestWait, TimeUnit.MILLISECONDS);
    }

    private static ServiceHealth measure(ServiceName name, Runnable question) {
        long start = System.nanoTime();
        Status status = Status.UP;

        try {
            question.run();
        } catch (RuntimeException exception) {
            // The visitor hears only that it is down. The reason is for us.
            log.warn("The health check of {} failed: {}", name, exception.getMessage());
            status = Status.DOWN;
        }

        return new ServiceHealth(
                name, status, Duration.ofNanos(System.nanoTime() - start).toMillis());
    }
}
