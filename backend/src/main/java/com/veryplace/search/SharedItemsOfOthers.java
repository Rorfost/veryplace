package com.veryplace.search;

import java.util.UUID;

/** For the search in things of other people. The module {@code collections} answers, because it knows who can open what. */
public interface SharedItemsOfOthers {

    ItemsOfOthers find(UUID accountId);
}
