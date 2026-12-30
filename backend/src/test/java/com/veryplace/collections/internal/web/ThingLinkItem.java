package com.veryplace.collections.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.collections.internal.service.CollectionShareService;
import com.veryplace.collections.internal.service.ThingLinkService;
import com.veryplace.ownership.PrivateItem;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** One more link to a collection. */
@TestComponent
public class ThingLinkItem implements PrivateItem {

    private final ThingLinkService links;
    private final CollectionShareService shares;
    private final JdbcClient jdbc;

    ThingLinkItem(ThingLinkService links, CollectionShareService shares, JdbcClient jdbc) {
        this.links = links;
        this.shares = shares;
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/thing-links/{kind}/{itemId}/{linkId}";
    }

    @Override
    public String create(UUID ownerId) {
        String thing = ThingLinksItem.create(jdbc, shares, links, ownerId);
        UUID collectionId = UUID.fromString(thing.substring(thing.lastIndexOf('/') + 1));

        return thing + "/"
                + links.find(ownerId, AccessKind.COLLECTION, collectionId)
                        .getLast()
                        .item()
                        .id();
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of("PATCH /api/v1/thing-links/{kind}/{itemId}/{linkId}", "{\"label\": \"Family\"}");
    }

    @Override
    public Optional<String> findSaved(String address) {
        return Optional.of(jdbc.sql("SELECT CAST(i AS TEXT) FROM shared_items i WHERE id = ?")
                .param(UUID.fromString(address.substring(address.lastIndexOf('/') + 1)))
                .query(String.class)
                .optional()
                .orElse("deleted"));
    }
}
