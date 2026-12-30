package com.veryplace.notes.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.AccessService;
import com.veryplace.access.RightTooLowException;
import com.veryplace.collections.CollectionFullException;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.notes.internal.format.InvalidNoteException;
import com.veryplace.notes.internal.format.NoteTooLongException;
import com.veryplace.notes.internal.persistence.NoteFilter;
import com.veryplace.notes.internal.persistence.NotePreview;
import com.veryplace.notes.internal.service.NoteChangedException;
import com.veryplace.notes.internal.service.NoteExistsException;
import com.veryplace.notes.internal.service.NoteLimits;
import com.veryplace.notes.internal.service.NoteNotFoundException;
import com.veryplace.notes.internal.service.NotePage;
import com.veryplace.notes.internal.service.NoteService;
import com.veryplace.notes.internal.service.NoteShareService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notes")
@RequiredArgsConstructor
class NoteController {

    private final NoteService notes;
    private final NoteShareService shares;
    private final NoteLimits limits;
    private final AccessService access;
    private final NoteDescriber describer;

    @Operation(
            summary = "Create a note",
            description =
                    "Everything is optional. A new note is private: only its owner can read it. It can have up to 100,000"
                            + " characters. With a collection, the note goes into it at once and belongs to its owner.")
    @ApiErrors({
        InvalidNoteException.class,
        NoteTooLongException.class,
        NoteExistsException.class,
        CollectionNotFoundException.class,
        CollectionFullException.class,
        RightTooLowException.class,
        TooManyRequestsException.class
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    NoteResponse createNote(
            @AuthenticationPrincipal UUID accountId,
            @RequestParam(required = false) UUID collectionId,
            @Valid @RequestBody CreateNoteRequest request) {

        limits.checkNew(accountId);

        return describer.describe(accountId, notes.create(accountId, request.toNewNote(), collectionId));
    }

    @Operation(
            summary = "Show my notes",
            description =
                    "First the pinned notes, then the ones that changed last. The list has only the first 200 characters"
                            + " of each note. Notes in the trash are not in the list. A search finds the notes that"
                            + " have all words, and the beginning of a word is enough. Then the notes with all words in"
                            + " the title come first.")
    @ApiErrors(TooManyRequestsException.class)
    @GetMapping
    NotesResponse showMyNotes(
            @AuthenticationPrincipal UUID accountId,
            @Parameter(description = "Only the notes in this collection.") @RequestParam(required = false)
                    UUID collectionId,
            @Parameter(description = "Only the notes with this tag.") @RequestParam(required = false) UUID tagId,
            @Parameter(description = "Words to look for in the title and the text.")
                    @RequestParam(required = false)
                    @Size(max = 100)
                    String search,
            @Parameter(description = "The \"nextCursor\" of the page before. Leave it out for the first page.")
                    @RequestParam(required = false)
                    UUID cursor) {
        NoteFilter filter = new NoteFilter(collectionId, tagId);

        if (search == null || search.isBlank()) {
            return describe(accountId, notes.findPage(accountId, filter, cursor));
        }

        limits.checkSearch(accountId);

        return describe(accountId, notes.search(accountId, filter, search, cursor));
    }

    @Operation(summary = "Show a note", description = "Mine, or one that somebody shared with me.")
    @ApiErrors(NoteNotFoundException.class)
    @GetMapping("/{noteId}")
    NoteResponse showNote(@AuthenticationPrincipal UUID accountId, @PathVariable UUID noteId) {
        return describer.describe(accountId, notes.find(accountId, noteId));
    }

    @Operation(
            summary = "Save a new title or text of a note",
            description =
                    "Send the version that you got with the note. When the note has a newer text by now, for example"
                            + " from another device, nothing is saved and the error is NOTE_CHANGED. So no text is lost."
                            + " Sending the same text again is fine. Somebody with the right to edit can write too.")
    @ApiErrors({
        InvalidNoteException.class,
        NoteTooLongException.class,
        NoteNotFoundException.class,
        RightTooLowException.class,
        NoteChangedException.class,
        TooManyRequestsException.class
    })
    @PatchMapping("/{noteId}/text")
    WrittenNoteResponse writeNote(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID noteId,
            @Valid @RequestBody WriteNoteRequest request) {
        limits.checkChange(accountId);

        return WrittenNoteResponse.from(
                notes.write(accountId, noteId, request.version(), request.title(), request.readContent()));
    }

    @Operation(
            summary = "Pin a note or change its tags",
            description =
                    "A pinned note stays at the top of the list. A field that the request does not have stays the same."
                            + " The tags replace all tags of the note, and tags"
                            + " that are gone are left out.")
    @ApiErrors({NoteNotFoundException.class, TooManyRequestsException.class})
    @PatchMapping("/{noteId}")
    NoteResponse updateNote(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID noteId,
            @Valid @RequestBody UpdateNoteRequest request) {
        limits.checkChange(accountId);

        return describer.describe(accountId, notes.update(accountId, noteId, request.toChanges()));
    }

    @Operation(
            summary = "Delete a note",
            description = "The note goes to the trash. The owner can restore it for 30 days.")
    @ApiErrors(NoteNotFoundException.class)
    @DeleteMapping("/{noteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteNote(@AuthenticationPrincipal UUID accountId, @PathVariable UUID noteId) {
        notes.moveToTrash(accountId, noteId);
    }

    @Operation(
            summary = "Restore a deleted note",
            description =
                    "Works for 30 days after the note was deleted. A note that is not in the trash stays the same.")
    @ApiErrors({NoteNotFoundException.class, TooManyRequestsException.class})
    @PostMapping("/{noteId}/restore")
    NoteResponse restoreNote(@AuthenticationPrincipal UUID accountId, @PathVariable UUID noteId) {
        limits.checkChange(accountId);

        return describer.describe(accountId, notes.restore(accountId, noteId));
    }

    private NotesResponse describe(UUID accountId, NotePage page) {
        List<UUID> noteIds = page.notes().stream().map(NotePreview::id).toList();
        Set<UUID> shared = new HashSet<>(shares.findShared(accountId, noteIds));
        shared.addAll(access.findOpenForPeople(accountId, AccessKind.NOTE));

        return NotesResponse.from(page, shared);
    }
}
