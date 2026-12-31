package com.veryplace.sharing.internal.texts;

import com.veryplace.ownership.PrivateItem;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;

/** A shared text without any rules. */
@TestComponent
public class TextItem implements PrivateItem {

    private final TextService texts;

    TextItem(TextService texts) {
        this.texts = texts;
    }

    @Override
    public String address() {
        return "/api/v1/texts/{textId}";
    }

    @Override
    public String create(UUID ownerId) {
        var request = new CreateTextRequest("Trip", "Meet at 9", null, null, null, null, null, null);

        return "/api/v1/texts/" + texts.create(ownerId, request).id();
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of("PATCH /api/v1/texts/{textId}", "{\"content\": \"Meet at 10\"}");
    }
}
