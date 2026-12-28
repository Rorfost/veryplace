package com.veryplace.health.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.veryplace.health.internal.ServiceHealth.ServiceName;
import com.veryplace.health.internal.ServiceHealth.Status;
import com.veryplace.storage.FileStorage;
import com.veryplace.storage.StorageException;
import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.simple.JdbcClient;

class ServiceChecksTests {

    private final JdbcClient database = mock(JdbcClient.class, RETURNS_DEEP_STUBS);
    private final FileStorage storage = mock(FileStorage.class);
    private final ServiceChecks checks =
            new ServiceChecks(new HealthProperties("", Duration.ofMillis(300)), database, storage);

    @BeforeEach
    void everythingWorks() {
        when(storage.isOn()).thenReturn(true);
    }

    @Test
    void asksBothServices() {
        ServicesHealthResponse health = checks.checkAll();

        assertThat(health.status()).isEqualTo(Status.UP);
        assertThat(statusOfEach(health))
                .containsOnly(
                        Map.entry(ServiceName.DATABASE, Status.UP), Map.entry(ServiceName.FILE_STORAGE, Status.UP));
        verify(database).sql(anyString());
        verify(storage).checkConnection();
    }

    @Test
    void theDatabaseCanBeDownAlone() {
        when(database.sql(anyString())).thenThrow(new DataAccessResourceFailureException("Expected by the test"));

        ServicesHealthResponse health = checks.checkAll();

        assertThat(health.status()).isEqualTo(Status.DOWN);
        assertThat(statusOfEach(health))
                .containsOnly(
                        Map.entry(ServiceName.DATABASE, Status.DOWN), Map.entry(ServiceName.FILE_STORAGE, Status.UP));
    }

    @Test
    void theFileStorageCanBeDownAlone() {
        doThrow(new StorageException("Expected by the test")).when(storage).checkConnection();

        ServicesHealthResponse health = checks.checkAll();

        assertThat(health.status()).isEqualTo(Status.DOWN);
        assertThat(statusOfEach(health)).containsEntry(ServiceName.FILE_STORAGE, Status.DOWN);
    }

    // On a computer without ImageKit, nothing is broken.
    @Test
    void aStorageThatIsOffIsNoProblem() {
        when(storage.isOn()).thenReturn(false);

        ServicesHealthResponse health = checks.checkAll();

        assertThat(health.status()).isEqualTo(Status.UP);
        assertThat(statusOfEach(health)).containsEntry(ServiceName.FILE_STORAGE, Status.OFF);
        verify(storage, never()).checkConnection();
    }

    @Test
    void doesNotWaitForeverForAnAnswer() {
        doAnswer(_ -> {
                    Thread.sleep(Duration.ofSeconds(20));
                    return null;
                })
                .when(storage)
                .checkConnection();

        long start = System.nanoTime();
        ServicesHealthResponse health = checks.checkAll();

        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(5));
        assertThat(statusOfEach(health)).containsEntry(ServiceName.FILE_STORAGE, Status.DOWN);
    }

    // Everybody can open the address, so many visitors must not become many questions.
    @Test
    void remembersTheAnswerForAShortTime() {
        ServicesHealthResponse first = checks.checkAll();
        ServicesHealthResponse second = checks.checkAll();

        assertThat(second).isSameAs(first);
        verify(storage, times(1)).checkConnection();
    }

    private static Map<ServiceName, Status> statusOfEach(ServicesHealthResponse health) {
        return health.services().stream().collect(Collectors.toMap(ServiceHealth::name, ServiceHealth::status));
    }
}
