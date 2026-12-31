package com.veryplace.controls;

import java.time.Instant;
import java.util.Optional;

/** The message of the admin at the top of every page. Changing it is only for the module {@code admin}. */
public interface Announcements {

    /** Empty when there is none, or when its time is over. */
    Optional<Announcement> findCurrent();

    /**
     * Takes the place of the message before.
     *
     * @param until {@code null} when it stays until the admin removes it
     */
    void show(AnnouncementKind kind, String text, Instant until);

    void remove();
}
