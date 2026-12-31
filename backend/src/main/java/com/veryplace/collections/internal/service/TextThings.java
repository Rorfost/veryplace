package com.veryplace.collections.internal.service;

import com.veryplace.collections.NewThing;
import com.veryplace.collections.NewThing.Format;
import com.veryplace.collections.ThingKind;
import com.veryplace.sharing.SharedContents;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.WholeContent;
import org.springframework.stereotype.Component;

/** Shared texts for a collection. */
@Component
class TextThings extends SharedThings {

    TextThings(SharedContents contents) {
        super(contents, ThingKind.TEXT, SharedItemKind.TEXT);
    }

    @Override
    protected NewThing toNewThing(WholeContent text) {
        return NewThing.note(text.title(), text.text(), text.isCode() ? Format.CODE : Format.PLAIN);
    }
}
