package com.veryplace.sharing.internal.texts;

import com.veryplace.sharing.internal.persistence.SharedTextEntity;
import com.veryplace.sharing.internal.persistence.TextFormat;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What a visitor sees after opening a text.
 *
 * @param title empty when the text has no title
 */
public record OpenedTextResponse(@Schema(nullable = true) String title, String content, TextFormat format) {

    static OpenedTextResponse from(SharedTextEntity text) {
        return new OpenedTextResponse(text.getTitle(), text.getContent(), text.getFormat());
    }
}
