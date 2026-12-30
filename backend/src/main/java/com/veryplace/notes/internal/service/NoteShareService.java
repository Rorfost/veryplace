package com.veryplace.notes.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.CopyRules;
import com.veryplace.common.FrontendProperties;
import com.veryplace.notes.internal.persistence.NoteEntity;
import com.veryplace.notes.internal.persistence.NoteRepository;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.AnalyticsResponse;
import com.veryplace.sharing.RuleChanges;
import com.veryplace.sharing.ShareLink;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.SharedNote;
import com.veryplace.sharing.SharedNotes;
import com.veryplace.sharing.SharingService;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The links that owners make for their notes. {@link SharingService} has all rules, so a note works like a text.
 *
 * <p>The note does not know its link. A note in the trash gives nothing to a visitor, so its link is closed and works
 * again after a restore.
 */
@Service
@RequiredArgsConstructor
public class NoteShareService implements SharedNotes {

    private final NoteRepository notes;
    private final SharingService sharing;
    private final CopyRules copyRules;
    private final FrontendProperties frontend;

    /** @param name the end of the link. {@code null} gives a link with only a code */
    @Transactional
    public ShareLink share(UUID accountId, UUID noteId, String name, AccessRules rules) {
        // The lock makes sure that two clicks at the same moment do not make two links.
        notes.findAndLockByIdAndAccountId(noteId, accountId).orElseThrow(NoteNotFoundException::new);

        if (findLink(accountId, noteId).isPresent()) {
            throw new NoteAlreadySharedException();
        }

        return describe(sharing.share(accountId, SharedItemKind.NOTE, noteId, name, rules));
    }

    @Transactional
    public ShareLink change(UUID accountId, UUID noteId, RuleChanges changes) {
        return describe(sharing.change(accountId, findLinkId(accountId, noteId), changes));
    }

    /** Deletes the link and its numbers. The note stays, and is private again. */
    @Transactional
    public void stop(UUID accountId, UUID noteId) {
        sharing.delete(accountId, findLinkId(accountId, noteId));
    }

    @Transactional(readOnly = true)
    public AnalyticsResponse findAnalytics(UUID accountId, UUID noteId, int days, ZoneId timeZone) {
        return sharing.findAnalytics(accountId, findLinkId(accountId, noteId), days, timeZone);
    }

    /** The link with the code. It stays the same when the user changes the name. */
    @Transactional(readOnly = true)
    public String findCodeUrl(UUID accountId, UUID noteId) {
        SharedItem item = sharing.find(accountId, findLinkId(accountId, noteId));

        return frontend.addressOf(item.codePath());
    }

    @Transactional(readOnly = true)
    public Optional<ShareLink> findLink(UUID accountId, UUID noteId) {
        return Optional.ofNullable(
                        sharing.findLinksTo(accountId, List.of(noteId)).get(noteId))
                .map(this::describe);
    }

    /** Which of these notes other people can open now. */
    @Transactional(readOnly = true)
    public Set<UUID> findShared(UUID accountId, Collection<UUID> noteIds) {
        return sharing.findLinksTo(accountId, noteIds).entrySet().stream()
                .filter(link -> link.getValue().status() == SharedItemStatus.ACTIVE)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SharedNote> find(UUID ownerId, UUID noteId) {
        return notes.findByIdAndAccountId(noteId, ownerId)
                .map(note -> new SharedNote(
                        note.getTitle(),
                        note.getContent(),
                        note.getChangedAt(),
                        copyRules.isAllowed(ownerId, AccessKind.NOTE, noteId)));
    }

    private ShareLink describe(SharedItem item) {
        return new ShareLink(item, frontend.addressOf(item.path()));
    }

    private UUID findLinkId(UUID accountId, UUID noteId) {
        // A note in the trash is gone for its owner too, until it is restored.
        NoteEntity note = notes.findByIdAndAccountId(noteId, accountId).orElseThrow(NoteNotFoundException::new);

        return findLink(accountId, note.getId()).map(link -> link.item().id()).orElseThrow(NoteNotSharedException::new);
    }
}
