package com.veryplace.sharing.internal.texts;

import com.veryplace.common.FrontendProperties;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.AnalyticsResponse;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedItemPage;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import com.veryplace.sharing.internal.access.GuestItem;
import com.veryplace.sharing.internal.access.GuestItems;
import com.veryplace.sharing.internal.persistence.SharedTextEntity;
import com.veryplace.sharing.internal.persistence.SharedTextRepository;
import com.veryplace.sharing.internal.persistence.TextFormat;
import com.veryplace.sharing.internal.persistence.TextPreview;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Shared texts. */
@Service
@RequiredArgsConstructor
public class TextService {

    private static final int PREVIEW_LENGTH = 200;

    private final SharingService sharing;
    private final SharedTextRepository texts;
    private final FrontendProperties frontend;
    private final GuestItems guests;

    @Transactional
    TextResponse create(UUID accountId, CreateTextRequest request) {
        AccessRules rules =
                new AccessRules(request.opensAt(), request.expiresAt(), request.password(), request.maxOpens());
        SharedItem item = sharing.share(accountId, SharedItemKind.TEXT, request.name(), rules);

        SharedTextEntity text =
                texts.save(new SharedTextEntity(item.id(), request.title(), request.content(), request.format()));

        return toResponse(item, text);
    }

    /**
     * For somebody without an account.
     *
     * @param name the end of the link. {@code null} gives a link with only a code
     */
    @Transactional
    public GuestItem createForGuest(String title, String content, TextFormat format, String name) {
        GuestItem item = guests.share(SharedItemKind.TEXT, name);
        texts.save(new SharedTextEntity(item.id(), title, content, format));

        return item;
    }

    /** Both queries see the same moment, so an item that the user deletes in between cannot break the list. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    TextsResponse findPage(UUID accountId, UUID cursor) {
        SharedItemPage page = sharing.findPage(accountId, SharedItemKind.TEXT, cursor);

        List<UUID> ids = page.items().stream().map(SharedItem::id).toList();
        Map<UUID, TextPreview> previews = texts.findPreviews(ids, PREVIEW_LENGTH).stream()
                .collect(Collectors.toMap(TextPreview::sharedItemId, Function.identity()));

        List<TextPreviewResponse> items = page.items().stream()
                .map(item -> TextPreviewResponse.from(item, frontend.addressOf(item.path()), previews.get(item.id())))
                .toList();

        return new TextsResponse(items, page.nextCursor());
    }

    @Transactional(readOnly = true)
    TextResponse find(UUID accountId, UUID textId) {
        // First the owner, so we never load the text of somebody else.
        SharedItem item = sharing.find(accountId, textId);

        return toResponse(item, findText(textId));
    }

    @Transactional(readOnly = true)
    AnalyticsResponse findAnalytics(UUID accountId, UUID textId, int days, ZoneId timeZone) {
        refuseOtherKinds(textId);

        return sharing.findAnalytics(accountId, textId, days, timeZone);
    }

    /** The link with the code. It stays the same when the user changes the name. */
    @Transactional(readOnly = true)
    String findCodeUrl(UUID accountId, UUID textId) {
        refuseOtherKinds(textId);

        return frontend.addressOf(sharing.find(accountId, textId).codePath());
    }

    @Transactional
    TextResponse update(UUID accountId, UUID textId, UpdateTextRequest request) {
        refuseOtherKinds(textId);

        SharedItem item = sharing.change(accountId, textId, request.toRuleChanges());
        SharedTextEntity text = findText(textId);

        if (request.title() != null) {
            text.changeTitle(request.title().orElse(null));
        }

        if (request.content() != null) {
            text.changeContent(request.content());
        }

        if (request.format() != null) {
            text.changeFormat(request.format());
        }

        return toResponse(item, text);
    }

    /** The database deletes the content together with the shared item. */
    @Transactional
    void delete(UUID accountId, UUID textId) {
        refuseOtherKinds(textId);
        sharing.delete(accountId, textId);
    }

    /** Only {@link SharingService#open} may run this, because it checks if the visitor may see it. */
    public OpenedTextResponse findOpened(UUID itemId) {
        return OpenedTextResponse.from(findText(itemId));
    }

    /** Refuses the ID of another kind, such as a link. The sharing service checks the owner. */
    private void refuseOtherKinds(UUID textId) {
        if (!texts.existsById(textId)) {
            throw new SharedItemNotFoundException();
        }
    }

    private SharedTextEntity findText(UUID textId) {
        return texts.findById(textId).orElseThrow(SharedItemNotFoundException::new);
    }

    private TextResponse toResponse(SharedItem item, SharedTextEntity text) {
        return TextResponse.from(item, frontend.addressOf(item.path()), text);
    }
}
