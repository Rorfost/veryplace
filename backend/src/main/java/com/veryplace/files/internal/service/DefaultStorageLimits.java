package com.veryplace.files.internal.service;

import com.veryplace.files.StorageLimits;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;

/** One user can have another limit than the one from our settings. */
@Service
@RequiredArgsConstructor
class DefaultStorageLimits implements StorageLimits {

    private final JdbcClient jdbc;
    private final UsageProperties settings;

    /** {@code null} means that this user has no limit. */
    DataSize findMaxOf(UUID accountId) {
        return findOwn(accountId).map(DataSize::ofBytes).orElse(settings.maxFilesPerUser());
    }

    /** Empty when the user has the same limit as everybody else. */
    Optional<Long> findOwn(UUID accountId) {
        return jdbc.sql("SELECT max_bytes FROM storage_limits WHERE account_id = ?")
                .param(accountId)
                .query(Long.class)
                .optional();
    }

    @Override
    public void change(UUID accountId, Long maxBytes) {
        if (maxBytes == null) {
            jdbc.sql("DELETE FROM storage_limits WHERE account_id = ?")
                    .param(accountId)
                    .update();
            return;
        }

        jdbc.sql("""
                        INSERT INTO storage_limits (account_id, max_bytes) VALUES (?, ?)
                        ON CONFLICT (account_id) DO UPDATE SET max_bytes = excluded.max_bytes
                        """).params(accountId, maxBytes).update();
    }
}
