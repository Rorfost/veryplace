package com.veryplace.notes.internal.persistence;

import java.util.UUID;

/** @param notes how many notes are in the folder, without the trash */
public record NoteFolder(UUID id, String name, long notes) {}
