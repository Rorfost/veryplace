package com.veryplace.sharing.internal.links;

import com.veryplace.common.FrontendProperties;
import com.veryplace.common.UserInput;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.AnalyticsResponse;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedItemPage;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import com.veryplace.sharing.internal.access.GuestItem;
import com.veryplace.sharing.internal.access.GuestItems;
import com.veryplace.sharing.internal.persistence.ShortLinkEntity;
import com.veryplace.sharing.internal.persistence.ShortLinkRepository;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** Short links. */
@Service
@RequiredArgsConstructor
public class LinkService {

    /** Larger than every other ID, so all links are older. */
    private static final UUID BEFORE_THE_NEWEST = new UUID(-1, -1);

    private final TargetUrls targetUrls;
    private final SharingService sharing;
    private final ShortLinkRepository links;
    private final FrontendProperties frontend;
    private final WebsiteChecks websites;
    private final GuestItems guests;
    private final TransactionTemplate transaction;

    /** The same address twice gives two links, because each one has its own rules. */
    LinkResponse create(UUID accountId, CreateLinkRequest request) {
        String targetUrl = targetUrls.clean(request.targetUrl());
        Instant checkAgainAt = websites.refuseDangerous(targetUrl);
        AccessRules rules =
                new AccessRules(request.opensAt(), request.expiresAt(), request.password(), request.maxOpens());

        return transaction.execute(_ -> {
            SharedItem item = sharing.share(accountId, SharedItemKind.LINK, request.name(), rules);
            links.save(new ShortLinkEntity(item.id(), targetUrl, checkAgainAt));

            return toResponse(item, targetUrl);
        });
    }

    /**
     * For somebody without an account.
     *
     * @param name the end of the link. {@code null} gives a link with only a code
     */
    public GuestItem createForGuest(String typedUrl, String name) {
        String targetUrl = targetUrls.clean(typedUrl);
        Instant checkAgainAt = websites.refuseDangerous(targetUrl);

        return transaction.execute(_ -> {
            GuestItem item = guests.share(SharedItemKind.LINK, name);
            links.save(new ShortLinkEntity(item.id(), targetUrl, checkAgainAt));

            return item;
        });
    }

    /**
     * Both queries see the same moment, so an item that the user deletes in between cannot break the list.
     *
     * @param search {@code null} finds everything
     * @param targetUrl only links to this address. {@code null} finds all
     * @param working {@code null} finds links that people can open now, and the others
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    LinksResponse findPage(UUID accountId, String search, String targetUrl, Boolean working, UUID cursor) {
        List<ShortLinkEntity> found = links.search(
                accountId,
                cleanSearch(search),
                targetUrl == null ? null : targetUrls.clean(targetUrl),
                working == null ? List.of(true, false) : List.of(working),
                cursor == null ? BEFORE_THE_NEWEST : cursor,
                Instant.now(),
                // One more than we show, so we know if there is another page.
                Limit.of(SharedItemPage.SIZE + 1));

        List<ShortLinkEntity> page = found.stream().limit(SharedItemPage.SIZE).toList();
        List<UUID> ids = page.stream().map(ShortLinkEntity::getSharedItemId).toList();

        Map<UUID, SharedItem> items =
                sharing.findAll(accountId, ids).stream().collect(Collectors.toMap(SharedItem::id, Function.identity()));

        List<LinkResponse> answer = page.stream()
                .map(link -> toResponse(items.get(link.getSharedItemId()), link.getTargetUrl()))
                .toList();

        return new LinksResponse(answer, found.size() > SharedItemPage.SIZE ? ids.getLast() : null);
    }

    LinkResponse find(UUID accountId, UUID linkId) {
        websites.checkAgain(linkId);

        ShortLinkEntity link = findLink(linkId);

        return toResponse(sharing.find(accountId, linkId), link.getTargetUrl());
    }

    @Transactional(readOnly = true)
    AnalyticsResponse findAnalytics(UUID accountId, UUID linkId, int days, ZoneId timeZone) {
        findLink(linkId);

        return sharing.findAnalytics(accountId, linkId, days, timeZone);
    }

    /** The link with the code. It stays the same when the user changes the name. */
    @Transactional(readOnly = true)
    String findCodeUrl(UUID accountId, UUID linkId) {
        findLink(linkId);

        return frontend.addressOf(sharing.find(accountId, linkId).codePath());
    }

    LinkResponse update(UUID accountId, UUID linkId, UpdateLinkRequest request) {
        String newTargetUrl = request.targetUrl() == null ? null : targetUrls.clean(request.targetUrl());
        Instant checkAgainAt = newTargetUrl == null ? null : websites.refuseDangerous(newTargetUrl);

        return transaction.execute(_ -> {
            ShortLinkEntity link = findLink(linkId);
            SharedItem item = sharing.change(accountId, linkId, request.toRuleChanges());

            if (newTargetUrl != null) {
                link.changeTargetUrl(newTargetUrl, checkAgainAt);
            }

            return toResponse(item, link.getTargetUrl());
        });
    }

    /** The database deletes the address of the website together with the shared item. */
    @Transactional
    void delete(UUID accountId, UUID linkId) {
        findLink(linkId);
        sharing.delete(accountId, linkId);
    }

    /** Only {@link SharingService#open} may run this, because it checks if the visitor may see it. */
    public String findTargetUrl(UUID itemId) {
        return findLink(itemId).getTargetUrl();
    }

    /** Only the domain, such as "example.com". The rest of the address can be private. */
    public String findWebsite(UUID itemId) {
        String withoutScheme = findLink(itemId).getTargetUrl().replaceFirst("^https?://(www\\.)?", "");

        return withoutScheme.split("[/?#]", 2)[0];
    }

    /** A user can also search for a whole short link. We save only its end: the name or the code. */
    private String cleanSearch(String typed) {
        String search = UserInput.onOneLine(typed);

        if (search == null) {
            return "";
        }

        String ourLinks = frontend.addressOf("/s/").replaceFirst("^https?://", "");
        String end = search.contains(ourLinks) ? search.substring(search.lastIndexOf('/') + 1) : search;

        return end.toLowerCase(Locale.ROOT);
    }

    /** Refuses the ID of another kind, such as a text. The sharing service checks the owner. */
    private ShortLinkEntity findLink(UUID linkId) {
        return links.findById(linkId).orElseThrow(SharedItemNotFoundException::new);
    }

    private LinkResponse toResponse(SharedItem item, String targetUrl) {
        return LinkResponse.from(item, frontend.addressOf(item.path()), targetUrl);
    }
}
