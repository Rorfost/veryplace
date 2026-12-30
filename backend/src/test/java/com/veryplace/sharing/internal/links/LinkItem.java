package com.veryplace.sharing.internal.links;

import com.veryplace.ownership.PrivateItem;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;

/** A short link without any rules. */
@TestComponent
public class LinkItem implements PrivateItem {

    private final LinkService links;

    LinkItem(LinkService links) {
        this.links = links;
    }

    @Override
    public String address() {
        return "/api/v1/links/{linkId}";
    }

    @Override
    public String create(UUID ownerId) {
        var request = new CreateLinkRequest("https://example.com", null, null, null, null, null);

        return "/api/v1/links/" + links.create(ownerId, request).id();
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of("PATCH /api/v1/links/{linkId}", "{\"targetUrl\": \"https://example.com/other\"}");
    }
}
