package com.veryplace.sharing.internal.visitors;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.sharing.CollectionPreview;
import com.veryplace.sharing.LinkRole;
import com.veryplace.sharing.OpenRules;
import com.veryplace.sharing.OpenedNoteResponse;
import com.veryplace.sharing.SharedCollections;
import com.veryplace.sharing.SharedFile;
import com.veryplace.sharing.SharedFiles;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedNote;
import com.veryplace.sharing.SharedNotes;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.Visit;
import com.veryplace.sharing.Visitor;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import com.veryplace.sharing.internal.links.LinkService;
import com.veryplace.sharing.internal.links.WebsiteChecks;
import com.veryplace.sharing.internal.persistence.SharedItemEntity;
import com.veryplace.sharing.internal.secrets.SecretService;
import com.veryplace.sharing.internal.texts.TextService;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Opens shared items for everyone who has the link. */
@Service
@RequiredArgsConstructor
class VisitorService {

    /** Every download uses our traffic. High enough for a college, where many people share one network. */
    private static final RateLimit FILES_PER_HOUR = new RateLimit("shared-file-open", 300, Duration.ofHours(1));

    private final SharingService sharing;
    private final LinkService links;
    private final WebsiteChecks websites;
    private final TextService texts;
    private final SecretService secrets;
    private final SharedFiles files;
    private final SharedNotes notes;
    private final SharedCollections collections;
    private final DefaultSharedVisits visits;
    private final RateLimiter rateLimiter;

    /**
     * Opens a link at once when the visitor needs no password and the open uses nothing up. Otherwise it counts nothing,
     * so previews of chat apps and reloading the page are harmless.
     *
     * <p>A link of a guest never opens at once. The visitor first sees where it goes.
     *
     * <p>Every other kind has a page of ours, and this page opens it.
     */
    SharedItemResponse look(SharedItemEntity item, Visitor visitor) {
        checkWebsite(item);

        OpenRules rules = sharing.look(item.getId());

        if (rules.opensAt() != null) {
            return SharedItemResponse.notOpenYet(item.getKind(), rules.opensAt());
        }

        boolean isLink = item.getKind() == SharedItemKind.LINK;
        String website = isLink && item.isFromGuest() ? links.findWebsite(item.getId()) : null;
        boolean opensAtOnce = isLink && website == null && !rules.hasPassword() && !rules.hasOpenLimit();

        String targetUrl = opensAtOnce ? count(item, null, visitor).targetUrl() : null;
        SharedFile file = item.getKind() == SharedItemKind.FILE ? findFile(item) : null;

        if (item.getKind() == SharedItemKind.NOTE) {
            // Only to say now that the link is closed, and not after the click.
            findNote(item);
        }

        CollectionPreview collection = item.getKind() == SharedItemKind.COLLECTION ? findCollection(item) : null;
        boolean hidesItsName = rules.hasPassword() || rules.hasOpenLimit() || collects(item);

        return new SharedItemResponse(
                item.getKind(),
                null,
                rules.hasPassword(),
                rules.hasOpenLimit(),
                website,
                targetUrl,
                file == null || rules.hasPassword() ? null : SharedFileResponse.from(file),
                collects(item),
                collection == null || hidesItsName ? null : LinkPreviewResponse.from(collection));
    }

    OpenedItemResponse open(SharedItemEntity item, String password, Visitor visitor) {
        checkWebsite(item);

        if (item.getKind() == SharedItemKind.FILE) {
            rateLimiter.check(FILES_PER_HOUR, visitor.address());
        }

        return count(item, password, visitor);
    }

    private OpenedItemResponse count(SharedItemEntity item, String password, Visitor visitor) {
        return sharing.open(item.getId(), password, visitor, () -> findContent(item));
    }

    /** Before the rules, so a link that was dangerous can open again when its website is fine. */
    private void checkWebsite(SharedItemEntity item) {
        if (item.getKind() == SharedItemKind.LINK) {
            websites.checkAgain(item.getId());
        }
    }

    private OpenedItemResponse findContent(SharedItemEntity item) {
        return switch (item.getKind()) {
            case LINK -> OpenedItemResponse.link(links.findTargetUrl(item.getId()));
            case TEXT -> OpenedItemResponse.text(texts.findOpened(item.getId()));
            case SECRET -> OpenedItemResponse.secret(secrets.takeEncryptedText(item.getId()));
            case FILE -> openFile(item);
            case NOTE -> openNote(item);
            case COLLECTION -> openCollection(item);
        };
    }

    private OpenedItemResponse openFile(SharedItemEntity item) {
        SharedFile file = findFile(item);
        OpenedFileResponse opened = OpenedFileResponse.from(file, files.allowDownload(item.getId()));

        return OpenedItemResponse.file(opened, file.canSaveCopy() ? visits.start(item.getId()) : null);
    }

    private OpenedItemResponse openNote(SharedItemEntity item) {
        SharedNote note = findNote(item);

        String key = visits.start(item.getId());
        String pictures = Visit.addressOfPictures(DefaultSharedVisits.pictureKeyOf(key), item.getContentId());

        return OpenedItemResponse.note(
                OpenedNoteResponse.from(note, pictures),
                item.isVisitorsCanEdit() ? key : null,
                note.canSaveCopy() ? key : null);
    }

    private OpenedItemResponse openCollection(SharedItemEntity item) {
        findCollection(item);
        String key = visits.start(item.getId());

        return OpenedItemResponse.collection(
                new OpenedCollectionResponse(key, collects(item), item.getOpensAt() != null),
                item.isVisitorsCanEdit() ? key : null);
    }

    private static boolean collects(SharedItemEntity item) {
        return item.getRole() == LinkRole.COLLECT;
    }

    /** It can be in the trash too. */
    private CollectionPreview findCollection(SharedItemEntity item) {
        return collections
                .find(item.getAccountId(), item.getContentId())
                .orElseThrow(SharedItemTurnedOffException::new);
    }

    /** The file can be in the trash. For a visitor, this is the same as a link that is turned off. */
    private SharedFile findFile(SharedItemEntity item) {
        return files.find(item.getId()).orElseThrow(SharedItemTurnedOffException::new);
    }

    /** The same for a note. */
    private SharedNote findNote(SharedItemEntity item) {
        return notes.find(item.getAccountId(), item.getContentId()).orElseThrow(SharedItemTurnedOffException::new);
    }
}
