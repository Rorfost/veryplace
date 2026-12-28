package com.veryplace.notes.dashboard;

import java.util.List;
import java.util.UUID;

/** What a user wrote last. */
public interface RecentNotes {

    /** The note that changed last comes first, also before a pinned one. Never a note in the trash. */
    List<RecentNote> find(UUID accountId, int max);
}
