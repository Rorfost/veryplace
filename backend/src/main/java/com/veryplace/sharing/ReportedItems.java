package com.veryplace.sharing;

import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import java.util.Optional;
import java.util.UUID;

/** Finds what visitors report, for the module {@code feedback}. */
public interface ReportedItems {

    /**
     * Also finds an item that nobody can open now, because its owner may turn it on again.
     *
     * @param link the public link without the domain, such as "/s/k7m2xq9r" or "/s/raj/my-guide"
     * @param visitorAddress the network address, to stop someone who guesses links
     * @throws SharedItemNotFoundException when nothing has this link
     * @throws SharedItemBlockedException when VeryPlace already stopped it
     */
    ReportedItem find(String link, String visitorAddress);

    /** How the item is now. Empty when its owner deleted it. */
    Optional<ReportedItem> find(UUID itemId);
}
