package com.veryplace.collections.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.internal.service.CollectionShareService;
import com.veryplace.collections.internal.service.ThingLinkService;
import com.veryplace.ownership.PrivateItem;
import com.veryplace.sharing.AccessRules;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** All links to one collection. */
@TestComponent
public class ThingLinksItem implements PrivateItem {

    private final ThingLinkService links;
    private final CollectionShareService shares;
    private final JdbcClient jdbc;

    ThingLinksItem(ThingLinkService links, CollectionShareService shares, JdbcClient jdbc) {
        this.links = links;
        this.shares = shares;
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/thing-links/{kind}/{itemId}";
    }

    @Override
    public String create(UUID ownerId) {
        return create(jdbc, shares, links, ownerId);
    }

    /** With the link of the share box and one more. */
    static String create(JdbcClient jdbc, CollectionShareService shares, ThingLinkService links, UUID ownerId) {
        UUID collectionId = TestCollections.insert(jdbc, ownerId);
        AccessRules noRules = new AccessRules(null, null, null);
        shares.share(ownerId, collectionId, null, noRules);
        links.add(ownerId, AccessKind.COLLECTION, collectionId, "For my class", null, noRules);

        return "/api/v1/thing-links/COLLECTION/" + collectionId;
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of("POST /api/v1/thing-links/{kind}/{itemId}", "{\"label\": \"Family\"}");
    }
}
