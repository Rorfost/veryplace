package com.veryplace.notes.internal.service;

import com.veryplace.access.AccessService;
import com.veryplace.access.Right;
import com.veryplace.collections.NewThings;
import com.veryplace.collections.ThingKind;
import com.veryplace.notes.internal.format.NoteContent;
import com.veryplace.notes.internal.persistence.NoteEntity;
import com.veryplace.notes.internal.persistence.NoteFilter;
import com.veryplace.notes.internal.persistence.NoteList;
import com.veryplace.notes.internal.persistence.NotePreview;
import com.veryplace.notes.internal.persistence.NoteRepository;
import com.veryplace.search.SearchWords;
import com.veryplace.tags.UserTags;
import com.veryplace.trash.TrashTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NoteService {

    private static final int PAGE_SIZE = 20;

    /** With one more than a page has, we know if there is a next page. */
    private static final int ONE_MORE = PAGE_SIZE + 1;

    private final NoteRepository notes;
    private final UserTags tags;
    private final NoteList list;
    private final NoteVersionService versions;
    private final AccessService access;
    private final StoredNotePictures pictures;
    private final NewThings newThings;

    /**
     * The new note belongs to the owner of the collection.
     *
     * @param collectionId a collection that gets it at once. {@code null} for none
     */
    @Transactional
    public NoteEntity create(UUID accountId, NewNote newNote, UUID collectionId) {
        UUID ownerId = newThings.findOwner(accountId, collectionId);
        // The owner does not have the tags of somebody else, so they are left out.
        Set<UUID> tagIds = tags.findAndLock(ownerId, newNote.tagIds());
        NoteContent content = newNote.content();

        if (notes.insert(newNote.id(), ownerId, newNote.title(), content.json(), content.text()) == 0) {
            throw new NoteExistsException();
        }

        NoteEntity note = find(ownerId, newNote.id());
        note.changeTags(tagIds);
        note.startAs(accountId);
        pictures.keepAfterWriting(note, accountId, content.json());
        newThings.add(accountId, collectionId, ThingKind.NOTE, note.getId());

        return note;
    }

    /** @param cursor the last note of the page before. Empty for the first page */
    @Transactional(readOnly = true)
    public NotePage findPage(UUID accountId, NoteFilter filter, UUID cursor) {
        return toPage(list.find(accountId, filter, cursor, ONE_MORE));
    }

    /** @param typed what the user looks for. Only signs find nothing */
    @Transactional(readOnly = true)
    public NotePage search(UUID accountId, NoteFilter filter, String typed, UUID cursor) {
        SearchWords words = SearchWords.of(typed);

        return words.isEmpty()
                ? new NotePage(List.of(), null)
                : toPage(list.search(accountId, filter, words, cursor, ONE_MORE));
    }

    private static NotePage toPage(List<NotePreview> found) {
        List<NotePreview> page = found.stream().limit(PAGE_SIZE).toList();
        UUID nextCursor = found.size() > PAGE_SIZE ? page.getLast().id() : null;

        return new NotePage(page, nextCursor);
    }

    @Transactional(readOnly = true)
    public NoteEntity find(UUID accountId, UUID noteId) {
        return access.open(accountId, notes.findOfAnybody(noteId), Right.VIEW).orElseThrow(NoteNotFoundException::new);
    }

    /**
     * Saves a new title or text. The text from before can stay as an old version.
     *
     * @param seenVersion the version that the user had on the screen while writing
     * @param title {@code null} changes nothing, and an empty one removes the title
     * @param content {@code null} changes nothing
     */
    @Transactional
    public NoteEntity write(UUID accountId, UUID noteId, int seenVersion, Optional<String> title, NoteContent content) {
        NoteEntity note = access.open(accountId, notes.findAndLockOfAnybody(noteId), Right.EDIT)
                .orElseThrow(NoteNotFoundException::new);
        String newTitle = title == null ? note.getTitle() : title.orElse(null);

        // Also with an old version: the browser may send the same text again, because the first answer got lost.
        if (note.has(newTitle, content)) {
            return note;
        }

        if (note.getVersion() != seenVersion) {
            throw new NoteChangedException();
        }

        versions.keepBefore(note, accountId, content);
        note.write(accountId, newTitle, content);

        if (content != null) {
            pictures.keepAfterWriting(note, accountId, content.json());
        }

        return note;
    }

    @Transactional
    public NoteEntity update(UUID accountId, UUID noteId, NoteChanges changes) {
        // The tags come before the note, like when somebody deletes one of them.
        // The other way round, two changes could wait for each other forever.
        Set<UUID> tagIds = changes.tagIds() == null ? null : tags.findAndLock(accountId, changes.tagIds());

        NoteEntity note = findAndLock(accountId, noteId);

        if (changes.pinned() != null) {
            note.pin(changes.pinned());
        }

        if (tagIds != null) {
            note.changeTags(tagIds);
        }

        return note;
    }

    @Transactional
    public void moveToTrash(UUID accountId, UUID noteId) {
        findAndLock(accountId, noteId).moveToTrash();
    }

    /** A note that is not in the trash stays as it is, so the browser can safely ask two times. */
    @Transactional
    public NoteEntity restore(UUID accountId, UUID noteId) {
        notes.takeOutOfTrash(noteId, accountId, TrashTime.oldestDeletion());

        return findAndLock(accountId, noteId);
    }

    /** Two changes at the same moment must wait for each other. Otherwise a new text could undo the deletion. */
    private NoteEntity findAndLock(UUID accountId, UUID noteId) {
        return notes.findAndLockByIdAndAccountId(noteId, accountId).orElseThrow(NoteNotFoundException::new);
    }
}
