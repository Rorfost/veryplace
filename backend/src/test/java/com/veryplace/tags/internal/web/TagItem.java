package com.veryplace.tags.internal.web;

import com.veryplace.ownership.PrivateItem;
import com.veryplace.tags.internal.service.TagService;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;

@TestComponent
public class TagItem implements PrivateItem {

    private final TagService tags;

    TagItem(TagService tags) {
        this.tags = tags;
    }

    @Override
    public String address() {
        return "/api/v1/tags/{tagId}";
    }

    /** Each one has another name, because a user can have a name only once. */
    @Override
    public String create(UUID ownerId) {
        return "/api/v1/tags/"
                + tags.create(ownerId, UUID.randomUUID().toString()).getId();
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of("PATCH /api/v1/tags/{tagId}", "{\"name\": \"plans\"}");
    }
}
