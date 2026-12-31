package com.veryplace.controls.internal;

import com.veryplace.controls.Announcement;
import com.veryplace.controls.AnnouncementKind;
import com.veryplace.controls.Announcements;
import java.sql.Types;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class DefaultAnnouncements implements Announcements {

    private final JdbcClient jdbc;

    @Override
    public Optional<Announcement> findCurrent() {
        return jdbc.sql("""
                        SELECT kind, text, shown_until, created_at FROM announcement
                        WHERE shown_until IS NULL OR shown_until > now()
                        """).query(Announcement.class).optional();
    }

    @Override
    public void show(AnnouncementKind kind, String text, Instant until) {
        jdbc.sql("""
                        INSERT INTO announcement (kind, text, shown_until) VALUES (:kind, :text, :until)
                        ON CONFLICT (is_only) DO UPDATE
                        SET kind = :kind, text = :text, shown_until = :until, created_at = now()
                        """)
                .param("kind", kind.name())
                .param("text", text)
                .param("until", until == null ? null : until.atOffset(ZoneOffset.UTC), Types.TIMESTAMP_WITH_TIMEZONE)
                .update();
    }

    @Override
    public void remove() {
        jdbc.sql("DELETE FROM announcement").update();
    }
}
