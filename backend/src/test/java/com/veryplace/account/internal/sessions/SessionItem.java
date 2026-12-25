package com.veryplace.account.internal.sessions;

import com.veryplace.ownership.PrivateItem;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** A login on another device. */
@TestComponent
public class SessionItem implements PrivateItem {

    private final JdbcClient jdbc;

    SessionItem(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/sessions/{sessionId}";
    }

    @Override
    public String create(UUID ownerId) {
        var id = UUID.randomUUID().toString();

        jdbc.sql("INSERT INTO spring_session VALUES (?, ?, 0, ?, 86400, ?, ?)")
                .params(
                        id,
                        UUID.randomUUID().toString(),
                        System.currentTimeMillis(),
                        Long.MAX_VALUE,
                        ownerId.toString())
                .update();

        return "/api/v1/sessions/" + id;
    }
}
