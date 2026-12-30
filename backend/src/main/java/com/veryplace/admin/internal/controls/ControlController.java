package com.veryplace.admin.internal.controls;

import com.veryplace.controls.AppSwitch;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Changes for the whole app that need no new release. Each one is in the history. */
@RestController
@RequestMapping("/api/v1/admin/controls")
@RequiredArgsConstructor
class ControlController {

    private final ControlService controls;

    @Operation(
            summary = "Show what is on, and the message to everybody",
            description = "Sharing without an account must also be on in the settings of the server.")
    @GetMapping
    ControlsResponse showControls() {
        return controls.find();
    }

    @Operation(
            summary = "Turn a part of the app on or off",
            description = "It counts at once. What people already have stays and still works.")
    @PutMapping("/switches/{part}")
    ControlsResponse changeSwitch(
            @AuthenticationPrincipal UUID adminId,
            @PathVariable AppSwitch part,
            @Valid @RequestBody ChangeSwitchRequest request) {

        return controls.change(adminId, part, request.isOn());
    }

    @Operation(
            summary = "Show a message to everybody",
            description = "At the top of every page, also for visitors. It takes the place of the message before.")
    @PutMapping("/announcement")
    ControlsResponse showAnnouncement(
            @AuthenticationPrincipal UUID adminId, @Valid @RequestBody ShowAnnouncementRequest request) {

        return controls.announce(adminId, request);
    }

    @Operation(
            summary = "Remove the message to everybody",
            description = "Nobody sees it anymore. Without a message, nothing changes.")
    @DeleteMapping("/announcement")
    ControlsResponse removeAnnouncement(@AuthenticationPrincipal UUID adminId) {
        return controls.removeAnnouncement(adminId);
    }
}
