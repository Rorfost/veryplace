package com.veryplace.dashboard.internal.web;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.veryplace.bookmarks.dashboard.RecentBookmark;
import com.veryplace.notes.dashboard.RecentNote;
import com.veryplace.sharing.dashboard.WorkingLink;
import com.veryplace.tasks.dashboard.DueTask;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** A few items of each kind, for the first page after the login. */
record DashboardResponse(
        List<DashboardTask> tasks,
        List<DashboardNote> notes,
        List<DashboardBookmark> bookmarks,
        List<DashboardLink> links) {

    static DashboardResponse from(
            List<DueTask> tasks, List<RecentNote> notes, List<RecentBookmark> bookmarks, List<WorkingLink> links) {
        return new DashboardResponse(
                tasks.stream().map(DashboardTask::from).toList(),
                notes.stream().map(DashboardNote::from).toList(),
                bookmarks.stream().map(DashboardBookmark::from).toList(),
                links.stream().map(DashboardLink::from).toList());
    }

    /** An open task. */
    record DashboardTask(UUID id, String title, DashboardDue due) {

        static DashboardTask from(DueTask task) {
            return new DashboardTask(task.id(), task.title(), new DashboardDue(task.dueDate(), task.dueTime()));
        }
    }

    /** @param time empty when the whole day is fine */
    record DashboardDue(
            LocalDate date,

            @Schema(type = "string", example = "09:30", nullable = true) @JsonFormat(pattern = "HH:mm")
            LocalTime time) {}

    /**
     * @param title empty when the note has no title
     * @param preview at most the first 200 characters, without a format
     */
    record DashboardNote(UUID id, @Schema(nullable = true) String title, String preview, Instant changedAt) {

        static DashboardNote from(RecentNote note) {
            return new DashboardNote(note.id(), note.title(), note.preview(), note.changedAt());
        }
    }

    /**
     * @param title empty when the user and the website have none
     * @param lookingUp true while we ask the website for its title. Ask again in a moment
     */
    record DashboardBookmark(
            UUID id, String url, @Schema(nullable = true) String title, boolean lookingUp, Instant createdAt) {

        static DashboardBookmark from(RecentBookmark bookmark) {
            return new DashboardBookmark(
                    bookmark.id(), bookmark.url(), bookmark.title(), bookmark.lookingUp(), bookmark.createdAt());
        }
    }

    /**
     * A short link that people can open now.
     *
     * @param shortUrl the address that people share
     * @param targetUrl the page that it opens
     * @param expiresAt when it stops working. Empty when it has no end
     * @param maxOpens how often it can be opened. Empty when there is no limit
     * @param openCount how often it was opened
     */
    record DashboardLink(
            UUID id,
            String shortUrl,
            String targetUrl,
            @Schema(nullable = true) Instant expiresAt,
            @Schema(nullable = true) Integer maxOpens,
            long openCount,
            Instant createdAt) {

        static DashboardLink from(WorkingLink link) {
            return new DashboardLink(
                    link.id(),
                    link.shortUrl(),
                    link.targetUrl(),
                    link.expiresAt(),
                    link.maxOpens(),
                    link.openCount(),
                    link.createdAt());
        }
    }
}
