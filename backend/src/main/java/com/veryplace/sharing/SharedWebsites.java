package com.veryplace.sharing;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

/** The same check as for short links, for websites that visitors see in something else, such as a collection. */
public interface SharedWebsites {

    /**
     * Checks the websites that we do not know, or not since yesterday. Do not call it inside a transaction, because Google
     * may need a moment to answer.
     */
    void checkAgain(Collection<String> addresses);

    /** The ones that we know as dangerous. */
    Set<String> findDangerous(Collection<String> addresses);

    /** How many websites visitors may see in one collection of this user. A new account has a limit, as for links. */
    int findMaxOf(UUID ownerId);
}
