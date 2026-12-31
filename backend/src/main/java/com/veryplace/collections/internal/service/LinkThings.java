package com.veryplace.collections.internal.service;

import com.veryplace.collections.NewThing;
import com.veryplace.collections.ThingKind;
import com.veryplace.sharing.SharedContents;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.WholeContent;
import org.springframework.stereotype.Component;

/** Short links for a collection. They are in {@code sharing}, and that module must not know collections. */
@Component
class LinkThings extends SharedThings {

    LinkThings(SharedContents contents) {
        super(contents, ThingKind.LINK, SharedItemKind.LINK);
    }

    @Override
    protected NewThing toNewThing(WholeContent link) {
        return NewThing.bookmark(link.targetUrl(), null);
    }
}
