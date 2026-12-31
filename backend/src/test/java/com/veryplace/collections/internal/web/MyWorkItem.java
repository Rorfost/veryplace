package com.veryplace.collections.internal.web;

import com.veryplace.collections.TestCollections;
import com.veryplace.ownership.PrivateItem;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Something that I have to do. Nobody else can change it here, also not the one who gave it. */
@TestComponent
public class MyWorkItem implements PrivateItem {

    private final JdbcClient jdbc;

    MyWorkItem(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/my-work/{workId}";
    }

    @Override
    public String create(UUID ownerId) {
        return "/api/v1/my-work/" + WorkItem.insertWork(jdbc, TestCollections.insert(jdbc, ownerId), ownerId);
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of(
                "PUT /api/v1/my-work/{workId}",
                "{\"isDone\": true}",
                "PUT /api/v1/my-work/{workId}/reminder",
                "{\"remindAt\": \"%s\"}".formatted(Instant.now().plus(Duration.ofDays(1))));
    }

    @Override
    public Optional<String> findSaved(String address) {
        return Optional.of(WorkItem.findSaved(jdbc, address));
    }
}
