package com.veryplace.profiles.internal.service;

import com.veryplace.collections.ThingsWithLink.ThingWithLink;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;

/**
 * A thing on the page, as it is now.
 *
 * @param whyHidden empty when visitors see it
 */
public record ShownThing(SharedItemKind kind, ThingWithLink thing, SharedItem link, WhyHidden whyHidden) {}
