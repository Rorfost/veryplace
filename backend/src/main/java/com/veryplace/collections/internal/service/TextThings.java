package com.veryplace.collections.internal.service;

import com.veryplace.collections.ThingKind;
import com.veryplace.sharing.SharedContents;
import com.veryplace.sharing.SharedItemKind;
import org.springframework.stereotype.Component;

/** Shared texts for a collection. */
@Component
class TextThings extends SharedThings {

    TextThings(SharedContents contents) {
        super(contents, ThingKind.TEXT, SharedItemKind.TEXT);
    }
}
