package com.veryplace.files.internal.web;

import com.veryplace.files.internal.service.WaitingFileService;
import com.veryplace.ownership.PrivateItem;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;

/** A file that somebody without an account sent for a collection of the owner. */
@TestComponent
public class WaitingFileItem implements PrivateItem {

    private final WaitingFileService waitingFiles;
    private final JdbcClient jdbc;

    WaitingFileItem(WaitingFileService waitingFiles, JdbcClient jdbc) {
        this.waitingFiles = waitingFiles;
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/waiting-files/{fileId}";
    }

    @Override
    public String create(UUID ownerId) {
        var content = new MockMultipartFile(
                "file", "trip.txt", "text/plain", UUID.randomUUID().toString().getBytes(StandardCharsets.UTF_8));
        var saved = new AtomicReference<UUID>();
        waitingFiles.receive(ownerId, null, content, file -> saved.set(file.id()));

        return "/api/v1/waiting-files/" + saved.get();
    }

    @Override
    public Optional<String> findSaved(String address) {
        return jdbc.sql("SELECT CAST(f AS TEXT) FROM files f WHERE id = ?")
                .param(UUID.fromString(address.substring(address.lastIndexOf('/') + 1)))
                .query(String.class)
                .optional();
    }
}
