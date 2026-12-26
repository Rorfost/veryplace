package com.veryplace.files.internal.web;

import com.veryplace.files.internal.service.UploadService;
import com.veryplace.ownership.PrivateItem;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.mock.web.MockMultipartFile;

/** A small file. */
@TestComponent
public class FileItem implements PrivateItem {

    private final UploadService uploads;

    FileItem(UploadService uploads) {
        this.uploads = uploads;
    }

    @Override
    public String address() {
        return "/api/v1/files/{fileId}";
    }

    @Override
    public String create(UUID ownerId) {
        var content =
                new MockMultipartFile("file", "trip.txt", "text/plain", "Meet at 9".getBytes(StandardCharsets.UTF_8));

        return "/api/v1/files/" + uploads.upload(ownerId, content).getId();
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of("PATCH /api/v1/files/{fileId}", "{\"name\": \"plan.txt\"}");
    }
}
