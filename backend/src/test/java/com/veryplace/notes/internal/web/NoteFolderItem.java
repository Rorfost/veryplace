package com.veryplace.notes.internal.web;

import com.veryplace.notes.internal.service.NoteFolderService;
import com.veryplace.ownership.PrivateItem;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;

@TestComponent
public class NoteFolderItem implements PrivateItem {

    private final NoteFolderService folders;

    NoteFolderItem(NoteFolderService folders) {
        this.folders = folders;
    }

    @Override
    public String address() {
        return "/api/v1/note-folders/{folderId}";
    }

    /** Each one has another name, because a user can have a name only once. */
    @Override
    public String create(UUID ownerId) {
        return "/api/v1/note-folders/"
                + folders.create(ownerId, "Trips " + UUID.randomUUID()).getId();
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of("PATCH /api/v1/note-folders/{folderId}", "{\"name\": \"Work\"}");
    }
}
