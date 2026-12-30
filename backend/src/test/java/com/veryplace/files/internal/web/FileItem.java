package com.veryplace.files.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.common.TestPictures;
import com.veryplace.files.internal.service.FileShareService;
import com.veryplace.files.internal.service.UploadService;
import com.veryplace.ownership.SharedPrivateItem;
import com.veryplace.ownership.SharedPrivateItem.Shared;
import com.veryplace.sharing.AccessRules;
import java.awt.Color;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

/** A small file with a link. */
@TestComponent
public class FileItem implements SharedPrivateItem {

    private final UploadService uploads;
    private final FileShareService shares;

    FileItem(UploadService uploads, FileShareService shares) {
        this.uploads = uploads;
        this.shares = shares;
    }

    @Override
    public String address() {
        return "/api/v1/files/{fileId}";
    }

    @Override
    public String create(UUID ownerId) {
        UUID fileId = upload(ownerId);
        shares.share(ownerId, fileId, null, new AccessRules(null, null, null));

        return "/api/v1/files/" + fileId;
    }

    /** Only a file without a link can get one. */
    @Override
    public String createFor(String address, UUID ownerId) {
        if (address.endsWith("/preview")) {
            return "/api/v1/files/" + uploadPicture(ownerId);
        }

        return address.startsWith("POST ") ? "/api/v1/files/" + upload(ownerId) : create(ownerId);
    }

    /** Always with another content, because nobody can share the content of a file that we stopped. */
    private UUID upload(UUID ownerId) {
        String text = "Meet at 9 " + UUID.randomUUID();
        var content = new MockMultipartFile("file", "trip.txt", "text/plain", text.getBytes(StandardCharsets.UTF_8));

        return uploads.upload(ownerId, content, null).file().getId();
    }

    private UUID uploadPicture(UUID ownerId) {
        Color color = new Color(ThreadLocalRandom.current().nextInt());
        byte[] picture = TestPictures.draw("png", 40, 30, color);
        var content = new MockMultipartFile("file", "trip.png", MediaType.IMAGE_PNG_VALUE, picture);

        return uploads.upload(ownerId, content, null).file().getId();
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of(
                "PATCH /api/v1/files/{fileId}", "{\"name\": \"plan.txt\"}",
                "POST /api/v1/files/{fileId}/share", "{}",
                "PATCH /api/v1/files/{fileId}/share", "{\"maxOpens\": 5}");
    }

    @Override
    public Map<String, Right> rights() {
        return Map.of(
                "GET /api/v1/files/{fileId}", Right.VIEW,
                "GET /api/v1/files/{fileId}/content", Right.VIEW,
                "GET /api/v1/files/{fileId}/preview", Right.VIEW);
    }

    @Override
    public Shared sharedFor(String address, UUID ownerId) {
        return new Shared(AccessKind.FILE, SharedPrivateItem.lastIdOf(address));
    }
}
