package com.veryplace.community.internal.web;

import com.veryplace.ownership.PrivateItem;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Somebody who follows the user. */
@TestComponent
public class FollowerItem implements PrivateItem {

    private static final String ADDRESS = "/api/v1/my-followers/";

    private final JdbcClient jdbc;

    FollowerItem(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return ADDRESS + "{followerId}";
    }

    @Override
    public String create(UUID ownerId) {
        UUID follower = jdbc.sql("INSERT INTO accounts (email, name) VALUES (?, 'Ravi') RETURNING id")
                .param(UUID.randomUUID() + "@example.com")
                .query(UUID.class)
                .single();

        return ADDRESS
                + jdbc.sql("INSERT INTO people_followers (account_id, followed_id) VALUES (?, ?) RETURNING id")
                        .params(follower, ownerId)
                        .query(UUID.class)
                        .single();
    }
}
