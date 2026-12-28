package com.veryplace.dashboard.internal.web;

import com.veryplace.bookmarks.dashboard.RecentBookmarks;
import com.veryplace.notes.dashboard.RecentNotes;
import com.veryplace.sharing.dashboard.WorkingLinks;
import com.veryplace.tasks.dashboard.DueTasks;
import io.swagger.v3.oas.annotations.Operation;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
class DashboardController {

    /** Enough for one look. Each list has its own page for the rest. */
    private static final int ITEMS = 5;

    private final DueTasks tasks;
    private final RecentNotes notes;
    private final RecentBookmarks bookmarks;
    private final WorkingLinks links;

    @Operation(
            summary = "Show my dashboard",
            description =
                    "At most 5 items of each kind: open tasks that are late or due in the next 7 days, the notes that"
                            + " changed last, the newest bookmarks, and the newest short links that people can open.")
    @GetMapping
    DashboardResponse showMyDashboard(@AuthenticationPrincipal UUID accountId) {
        return DashboardResponse.from(
                tasks.find(accountId, ITEMS),
                notes.find(accountId, ITEMS),
                bookmarks.find(accountId, ITEMS),
                links.findNewest(accountId, ITEMS));
    }
}
