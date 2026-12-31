package com.veryplace.controls.internal;

import com.veryplace.controls.Announcement;
import com.veryplace.controls.Announcements;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/announcement")
@RequiredArgsConstructor
class AnnouncementController {

    private final Announcements announcements;

    @Operation(
            summary = "Show the message to everybody",
            description = "Needs no login. Our team writes it, for example before the app is away for a short time.")
    @GetMapping
    AnnouncementResponse showCurrentAnnouncement() {
        return new AnnouncementResponse(announcements.findCurrent().orElse(null));
    }

    /** @param announcement empty on most days */
    record AnnouncementResponse(@Schema(nullable = true) Announcement announcement) {}
}
