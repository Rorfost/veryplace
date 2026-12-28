package com.veryplace.bookmarks.internal.persistence;

import java.util.UUID;

/** @param bookmarks how many bookmarks are in the folder, without the trash */
public record BookmarkFolder(UUID id, String name, long bookmarks) {}
