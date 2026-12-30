package com.veryplace.notes.internal.web;

import com.veryplace.account.AccountService;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.notes.internal.persistence.NoteEntity;
import com.veryplace.notes.internal.persistence.NoteVersion;
import com.veryplace.notes.internal.service.NoteLimits;
import com.veryplace.notes.internal.service.NoteNotFoundException;
import com.veryplace.notes.internal.service.NoteShareService;
import com.veryplace.notes.internal.service.NoteVersionNotFoundException;
import com.veryplace.notes.internal.service.NoteVersionService;
import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The older texts of a note. */
@RestController
@RequestMapping("/api/v1/notes/{noteId}/versions")
@RequiredArgsConstructor
class NoteVersionController {

    private final NoteVersionService versions;
    private final NoteShareService shares;
    private final AccountService accounts;
    private final NoteLimits limits;

    @Operation(
            summary = "Show the old versions of my note",
            description =
                    "We keep about one text for each 10 minutes of writing, up to 50, for 30 days. Also the text before"
                            + " somebody else changed it, and before most of it was deleted. The newest is first. Only the"
                            + " owner of the note sees them.")
    @ApiErrors(NoteNotFoundException.class)
    @GetMapping
    NoteVersionsResponse showVersions(@AuthenticationPrincipal UUID accountId, @PathVariable UUID noteId) {
        List<NoteVersion> found = versions.findAll(accountId, noteId);
        var writers = found.stream()
                .map(NoteVersion::writtenBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return NoteVersionsResponse.from(found, accounts.findPeople(writers));
    }

    @Operation(summary = "Show the whole text of an old version")
    @ApiErrors({NoteNotFoundException.class, NoteVersionNotFoundException.class})
    @GetMapping("/{versionId}")
    OldNoteTextResponse showVersion(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID noteId, @PathVariable UUID versionId) {
        return OldNoteTextResponse.from(versions.find(accountId, noteId, versionId));
    }

    @Operation(
            summary = "Bring an old version back",
            description = "Its title and text take the place of the ones now, and those become an old version.")
    @ApiErrors({NoteNotFoundException.class, NoteVersionNotFoundException.class, TooManyRequestsException.class})
    @PostMapping("/{versionId}/restore")
    NoteResponse bringVersionBack(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID noteId, @PathVariable UUID versionId) {
        limits.checkChange(accountId);

        NoteEntity note = versions.bringBack(accountId, noteId, versionId);

        return NoteResponse.from(note, shares.findLink(accountId, noteId).orElse(null));
    }

    @Operation(summary = "Delete an old version", description = "It is gone at once. The note stays as it is.")
    @ApiErrors({NoteNotFoundException.class, NoteVersionNotFoundException.class})
    @DeleteMapping("/{versionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteVersion(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID noteId, @PathVariable UUID versionId) {
        versions.delete(accountId, noteId, versionId);
    }

    @Operation(
            summary = "Delete all old versions of a note",
            description = "They are gone at once. The note stays as it is.")
    @ApiErrors(NoteNotFoundException.class)
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteAllVersions(@AuthenticationPrincipal UUID accountId, @PathVariable UUID noteId) {
        versions.deleteAll(accountId, noteId);
    }
}
