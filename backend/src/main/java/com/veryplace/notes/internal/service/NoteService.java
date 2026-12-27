package com.veryplace.notes.internal.service;

import com.veryplace.notes.internal.format.NoteContent;
import com.veryplace.notes.internal.persistence.NoteEntity;
import com.veryplace.notes.internal.persistence.NoteList;
import com.veryplace.notes.internal.persistence.NotePreview;
import com.veryplace.notes.internal.persistence.NoteRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NoteService {

    private static final int PAGE_SIZE = 20;

    private final NoteRepository notes;
    private final NoteList list;

    /** @param noteId a new ID from the browser, so sending the same note again never saves it two times */
    @Transactional
    public NoteEntity create(UUID accountId, UUID noteId, String title, NoteContent content) {
        if (notes.insert(noteId, accountId, title, content.json(), content.text()) == 0) {
            throw new NoteExistsException();
        }

        return find(accountId, noteId);
    }

    /** @param cursor the last note of the page before. Empty for the first page */
    @Transactional(readOnly = true)
    public NotePage findPage(UUID accountId, UUID cursor) {
        // One more than a page has, so we know if there is a next page.
        List<NotePreview> found = list.find(accountId, cursor, PAGE_SIZE + 1);
        List<NotePreview> page = found.stream().limit(PAGE_SIZE).toList();
        UUID nextCursor = found.size() > PAGE_SIZE ? page.getLast().id() : null;

        return new NotePage(page, nextCursor);
    }

    @Transactional(readOnly = true)
    public NoteEntity find(UUID accountId, UUID noteId) {
        return notes.findByIdAndAccountId(noteId, accountId).orElseThrow(NoteNotFoundException::new);
    }

    /**
     * Saves a new title or text.
     *
     * @param seenVersion the version that the user had on the screen while writing
     * @param title {@code null} changes nothing, and an empty one removes the title
     * @param content {@code null} changes nothing
     */
    @Transactional
    public NoteEntity write(UUID accountId, UUID noteId, int seenVersion, Optional<String> title, NoteContent content) {
        NoteEntity note = findAndLock(accountId, noteId);
        String newTitle = title == null ? note.getTitle() : title.orElse(null);

        // Also with an old version: the browser may send the same text again, because the first answer got lost.
        if (note.has(newTitle, content)) {
            return note;
        }

        if (note.getVersion() != seenVersion) {
            throw new NoteChangedException();
        }

        note.write(newTitle, content);

        return note;
    }

    @Transactional
    public NoteEntity pin(UUID accountId, UUID noteId, boolean toTheTop) {
        NoteEntity note = findAndLock(accountId, noteId);
        note.pin(toTheTop);

        return note;
    }

    @Transactional
    public void moveToTrash(UUID accountId, UUID noteId) {
        findAndLock(accountId, noteId).moveToTrash();
    }

    /** A note that is not in the trash stays as it is, so the browser can safely ask two times. */
    @Transactional
    public NoteEntity restore(UUID accountId, UUID noteId) {
        notes.takeOutOfTrash(noteId, accountId, NoteTrash.endOfTheTrash());

        return find(accountId, noteId);
    }

    /** Two changes at the same moment must wait for each other. Otherwise a new text could undo the deletion. */
    private NoteEntity findAndLock(UUID accountId, UUID noteId) {
        return notes.findAndLockByIdAndAccountId(noteId, accountId).orElseThrow(NoteNotFoundException::new);
    }
}
