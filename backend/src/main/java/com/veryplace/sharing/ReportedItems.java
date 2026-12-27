package com.veryplace.sharing;

import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;

/** Finds what a visitor reports, for the module {@code feedback}. */
public interface ReportedItems {

    /**
     * Also finds an item that nobody can open now, because its owner may turn it on again.
     *
     * @param link the public link without the domain, such as "/s/k7m2xq9r" or "/s/raj/my-trip"
     * @param visitorAddress the network address, to stop someone who guesses links
     * @throws SharedItemNotFoundException when nothing has this link
     * @throws SharedItemBlockedException when VeryPlace already stopped it
     */
    ReportedItem find(String link, String visitorAddress);
}
