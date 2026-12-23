package com.veryplace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.transaction.support.TransactionTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class EventPublicationTests {

    @Autowired
    ApplicationEventPublisher events;

    @Autowired
    TransactionTemplate transaction;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestListener listener;

    @Test
    void keepsEventUntilItIsHandled() {
        var event = new SlowEvent(UUID.randomUUID());

        publish(event);

        assertThat(statusesOf(event.id())).hasSize(1);

        listener.finish();

        await().untilAsserted(() -> assertThat(statusesOf(event.id())).isEmpty());
    }

    @Test
    void keepsEventWhenHandlingFails() {
        var event = new FailingEvent(UUID.randomUUID());

        publish(event);

        await().untilAsserted(() -> assertThat(statusesOf(event.id())).containsExactly("FAILED"));
    }

    private void publish(Object event) {
        transaction.executeWithoutResult(status -> events.publishEvent(event));
    }

    private List<String> statusesOf(UUID eventId) {
        return jdbc.sql("SELECT status FROM event_publication WHERE serialized_event LIKE ?")
                .param("%" + eventId + "%")
                .query(String.class)
                .list();
    }

    record SlowEvent(UUID id) {}

    record FailingEvent(UUID id) {}

    static class TestListener {

        private final CountDownLatch finished = new CountDownLatch(1);

        void finish() {
            finished.countDown();
        }

        @ApplicationModuleListener
        void on(SlowEvent event) throws InterruptedException {
            if (!finished.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("The test did not let the listener finish");
            }
        }

        @ApplicationModuleListener
        void on(FailingEvent event) {
            throw new IllegalStateException("Expected by the test");
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ListenerConfiguration {

        @Bean
        TestListener testListener() {
            return new TestListener();
        }
    }
}
