package com.veryplace.sharing;

import java.util.List;
import java.util.UUID;

/**
 * One page of a long list.
 *
 * @param nextCursor asks for the next page. Empty on the last page
 */
public record SharedItemPage(List<SharedItem> items, UUID nextCursor) {

    /** How many items one page has. */
    public static final int SIZE = 20;
}
