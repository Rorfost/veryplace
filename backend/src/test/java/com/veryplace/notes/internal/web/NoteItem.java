package com.veryplace.notes.internal.web;

import com.veryplace.notes.internal.format.NoteContent;
import com.veryplace.notes.internal.service.NewNote;
import com.veryplace.notes.internal.service.NoteService;
import com.veryplace.ownership.PrivateItem;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;

@TestComponent
public class NoteItem implements PrivateItem {

    private final NoteService notes;

    NoteItem(NoteService notes) {
        this.notes = notes;
    }

    @Override
    public String address() {
        return "/api/v1/notes/{noteId}";
    }

    @Override
    public String create(UUID ownerId) {
        UUID noteId = UUID.randomUUID();
        notes.create(ownerId, new NewNote(noteId, null, List.of(), "Trip", NoteContent.EMPTY));

        return "/api/v1/notes/" + noteId;
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of(
                "PATCH /api/v1/notes/{noteId}", "{\"pinned\": true}",
                "PATCH /api/v1/notes/{noteId}/text", "{\"version\": 1, \"title\": \"Plan\"}");
    }
}
