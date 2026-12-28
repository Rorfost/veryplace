package com.veryplace.ownership;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUsers;
import com.veryplace.common.ApiException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.EnumSource.Mode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Makes typical mistakes on purpose. A check that never fails would protect nobody. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    TestUsers.class,
    OwnershipCheck.class,
    OwnershipCheckTests.SampleNotes.class
})
@SpringBootTest
@AutoConfigureMockMvc
class OwnershipCheckTests {

    enum Mistake {
        NONE(""),
        LISTS_ALL_NOTES("GET /test/notes must not show the item to a stranger"),
        SHOWS_ANY_NOTE("GET /test/notes/{noteId} must answer 404"),
        SAYS_THAT_THE_NOTE_EXISTS("must answer the same as for an item that does not exist"),
        ANSWERS_FORBIDDEN("must answer 404 to a stranger"),
        CHANGES_ANY_NOTE("PATCH /test/notes/{noteId} must answer 404"),
        CHANGES_BEFORE_IT_CHECKS("PATCH /test/notes/{noteId} must change nothing"),
        DELETES_ANY_NOTE("DELETE /test/notes/{noteId} must answer 404"),
        PINS_ANY_NOTE("POST /test/notes/{noteId}/pin must answer 404"),
        NEVER_PINS("POST /test/notes/{noteId}/pin must work for the owner");

        private final String complaint;

        Mistake(String complaint) {
            this.complaint = complaint;
        }
    }

    @Autowired
    OwnershipCheck ownership;

    @Autowired
    SampleNotes notes;

    @BeforeEach
    void startWithoutNotes() {
        notes.saved.clear();
    }

    @Test
    void acceptsNotesThatBelongToOneUser() throws Exception {
        notes.mistake = Mistake.NONE;

        ownership.check(notes);
    }

    @ParameterizedTest
    @EnumSource(mode = Mode.EXCLUDE, names = "NONE")
    void findsTheMistake(Mistake mistake) {
        notes.mistake = mistake;

        assertThatThrownBy(() -> ownership.check(notes))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining(mistake.complaint);
    }

    @RestController
    @RequestMapping("/test/notes")
    static class SampleNotes implements PrivateItem {

        record Note(UUID id, UUID ownerId, String title) {}

        record NoteRequest(String title) {}

        final Map<UUID, Note> saved = new ConcurrentHashMap<>();
        Mistake mistake;

        @GetMapping
        List<Note> list(@AuthenticationPrincipal UUID accountId) {
            return saved.values().stream()
                    .filter(note -> mistake == Mistake.LISTS_ALL_NOTES || note.ownerId.equals(accountId))
                    .toList();
        }

        @GetMapping("/{noteId}")
        Note show(@PathVariable UUID noteId, @AuthenticationPrincipal UUID accountId) {
            return find(noteId, accountId, Mistake.SHOWS_ANY_NOTE);
        }

        @PatchMapping("/{noteId}")
        void rename(
                @PathVariable UUID noteId, @AuthenticationPrincipal UUID accountId, @RequestBody NoteRequest request) {

            if (mistake == Mistake.CHANGES_BEFORE_IT_CHECKS) {
                saved.computeIfPresent(noteId, (_, note) -> new Note(noteId, note.ownerId, request.title));
            }

            Note note = find(noteId, accountId, Mistake.CHANGES_ANY_NOTE);
            saved.put(noteId, new Note(noteId, note.ownerId, request.title));
        }

        @DeleteMapping("/{noteId}")
        void delete(@PathVariable UUID noteId, @AuthenticationPrincipal UUID accountId) {
            saved.remove(find(noteId, accountId, Mistake.DELETES_ANY_NOTE).id);
        }

        @PostMapping("/{noteId}/pin")
        void pin(@PathVariable UUID noteId, @AuthenticationPrincipal UUID accountId) {
            if (mistake == Mistake.NEVER_PINS) {
                throw new NoteNotFoundException("This note does not exist.");
            }

            find(noteId, accountId, Mistake.PINS_ANY_NOTE);
        }

        private Note find(UUID noteId, UUID accountId, Mistake forgetsTheOwner) {
            Note note = saved.get(noteId);

            if (note == null) {
                throw new NoteNotFoundException("This note does not exist.");
            }

            if (note.ownerId.equals(accountId) || mistake == forgetsTheOwner) {
                return note;
            }

            throw switch (mistake) {
                case SAYS_THAT_THE_NOTE_EXISTS -> new NoteNotFoundException("This note is private.");
                case ANSWERS_FORBIDDEN -> new NoteForbiddenException();
                default -> new NoteNotFoundException("This note does not exist.");
            };
        }

        // For the check

        @Override
        public String address() {
            return "/test/notes/{noteId}";
        }

        @Override
        public String create(UUID ownerId) {
            var note = new Note(UUID.randomUUID(), ownerId, "Shopping list");
            saved.put(note.id, note);

            return "/test/notes/" + note.id;
        }

        @Override
        public Map<String, String> bodies() {
            return Map.of("PATCH /test/notes/{noteId}", """
                    {"title": "Changed"}
                    """);
        }
    }

    static class NoteNotFoundException extends ApiException {

        NoteNotFoundException(String message) {
            super(HttpStatus.NOT_FOUND, "NOTE_NOT_FOUND", message);
        }
    }

    static class NoteForbiddenException extends ApiException {

        NoteForbiddenException() {
            super(HttpStatus.FORBIDDEN, "NOTE_FORBIDDEN", "This note belongs to someone else.");
        }
    }
}
