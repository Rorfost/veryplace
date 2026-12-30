package com.veryplace.notes.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.common.TestPictures;
import com.veryplace.notes.internal.format.NoteContent;
import com.veryplace.notes.internal.service.NewNote;
import com.veryplace.notes.internal.service.NotePictures;
import com.veryplace.notes.internal.service.NoteService;
import com.veryplace.ownership.SharedPrivateItem;
import com.veryplace.ownership.SharedPrivateItem.Shared;
import com.veryplace.storage.FileStorageTestConfiguration.FakeFileStorage;
import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import tools.jackson.databind.json.JsonMapper;

@TestComponent
public class NotePictureItem implements SharedPrivateItem {

    private final NoteService notes;
    private final NotePictures pictures;
    private final FakeFileStorage storage;

    NotePictureItem(NoteService notes, NotePictures pictures, FakeFileStorage storage) {
        this.notes = notes;
        this.pictures = pictures;
        this.storage = storage;
    }

    @Override
    public String address() {
        return "/api/v1/notes/{noteId}/pictures/{pictureId}";
    }

    @Override
    public String create(UUID ownerId) {
        storage.reset();

        UUID noteId = UUID.randomUUID();
        notes.create(ownerId, new NewNote(noteId, List.of(), "Trip", NoteContent.EMPTY), null);

        byte[] picture = TestPictures.draw("png", 64, 64, Color.BLUE);
        UUID pictureId =
                pictures.add(ownerId, noteId, new ByteArrayInputStream(picture)).id();

        String content = """
                {"type": "doc", "content": [
                    {"type": "picture", "attrs": {"pictureId": "%s", "width": 64, "height": 64}}]}
                """.formatted(pictureId);
        notes.write(
                ownerId, noteId, 1, null, NoteContent.read(JsonMapper.shared().readTree(content)));

        return "/api/v1/notes/%s/pictures/%s".formatted(noteId, pictureId);
    }

    @Override
    public Map<String, Right> rights() {
        return Map.of("GET /api/v1/notes/{noteId}/pictures/{pictureId}", Right.VIEW);
    }

    @Override
    public Shared sharedFor(String address, UUID ownerId) {
        String noteAddress = address.substring(0, address.indexOf("/pictures/"));

        return new Shared(AccessKind.NOTE, SharedPrivateItem.lastIdOf(noteAddress));
    }
}
