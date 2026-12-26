package com.veryplace.storage.internal.provider;

import com.veryplace.storage.FileKey;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Remembers under which ID ImageKit keeps each file. It deletes a file only by this ID, not by our key. */
@RequiredArgsConstructor
class StoredFiles {

    private static final String SERVICE = "IMAGEKIT";

    private final JdbcClient jdbc;

    void remember(FileKey key, String serviceId) {
        jdbc.sql("""
                        INSERT INTO stored_files (file_key, service, service_id) VALUES (?, ?, ?)
                        ON CONFLICT (file_key) DO UPDATE SET service = excluded.service, service_id = excluded.service_id
                        """).params(key.value(), SERVICE, serviceId).update();
    }

    Optional<String> findServiceId(FileKey key) {
        return jdbc.sql("SELECT service_id FROM stored_files WHERE file_key = ? AND service = ?")
                .params(key.value(), SERVICE)
                .query(String.class)
                .optional();
    }

    void forget(FileKey key) {
        jdbc.sql("DELETE FROM stored_files WHERE file_key = ?")
                .param(key.value())
                .update();
    }
}
