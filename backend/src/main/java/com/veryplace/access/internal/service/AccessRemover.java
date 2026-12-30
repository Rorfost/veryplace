package com.veryplace.access.internal.service;

import com.veryplace.account.AccountDataRemover;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Every row is about two people, so it goes with the first one who leaves. */
@Component
@RequiredArgsConstructor
class AccessRemover implements AccountDataRemover {

    private final JdbcClient jdbc;

    @Override
    public void removeAll(UUID accountId) {
        jdbc.sql("DELETE FROM access_people WHERE owner_id = :id OR account_id = :id")
                .param("id", accountId)
                .update();
        jdbc.sql("DELETE FROM access_blocks WHERE account_id = :id OR blocked_id = :id")
                .param("id", accountId)
                .update();
        jdbc.sql("DELETE FROM access_closed WHERE owner_id = :id")
                .param("id", accountId)
                .update();

        jdbc.sql("DELETE FROM access_copies_off WHERE owner_id = :id")
                .param("id", accountId)
                .update();
    }
}
