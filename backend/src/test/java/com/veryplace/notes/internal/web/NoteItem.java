package com.veryplace.notes.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.notes.internal.format.NoteContent;
import com.veryplace.notes.internal.service.NewNote;
import com.veryplace.notes.internal.service.NoteService;
import com.veryplace.notes.internal.service.NoteShareService;
import com.veryplace.ownership.SharedPrivateItem;
import com.veryplace.ownership.SharedPrivateItem.Shared;
import com.veryplace.sharing.AccessRules;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;

@TestComponent
public class NoteItem implements SharedPrivateItem {

    private final NoteService notes;
    private final NoteShareService shares;

    NoteItem(NoteService notes, NoteShareService shares) {
        this.notes = notes;
        this.shares = shares;
    }

    @Override
    public String address() {
        return "/api/v1/notes/{noteId}";
    }

    @Override
    public String create(UUID ownerId) {
        UUID noteId = write(ownerId);
        shares.share(ownerId, noteId, null, new AccessRules(null, null, null));

        return "/api/v1/notes/" + noteId;
    }

    /** Only a note without a link can get one. */
    @Override
    public String createFor(String address, UUID ownerId) {
        return address.endsWith("/share") && address.startsWith("POST ")
                ? "/api/v1/notes/" + write(ownerId)
                : create(ownerId);
    }

    private UUID write(UUID ownerId) {
        UUID noteId = UUID.randomUUID();
        notes.create(ownerId, new NewNote(noteId, List.of(), "Trip", NoteContent.EMPTY), null);

        return noteId;
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of(
                "PATCH /api/v1/notes/{noteId}", "{\"pinned\": true}",
                "PATCH /api/v1/notes/{noteId}/text", "{\"version\": 1, \"title\": \"Plan\"}",
                "POST /api/v1/notes/{noteId}/share", "{}",
                "PATCH /api/v1/notes/{noteId}/share", "{\"maxOpens\": 5}");
    }

    @Override
    public Map<String, Right> rights() {
        return Map.of(
                "GET /api/v1/notes/{noteId}", Right.VIEW,
                "POST /api/v1/notes/{noteId}/pictures", Right.EDIT,
                "PATCH /api/v1/notes/{noteId}/text", Right.EDIT);
    }

    @Override
    public Shared sharedFor(String address, UUID ownerId) {
        return new Shared(AccessKind.NOTE, SharedPrivateItem.lastIdOf(address));
    }
}
