package com.veryplace.community.internal.service;

import java.util.List;
import java.util.UUID;

/** @param nextCursor send it back to get the next page. {@code null} on the last page */
public record DiscoverPage(List<ShownCollection> collections, UUID nextCursor) {}
