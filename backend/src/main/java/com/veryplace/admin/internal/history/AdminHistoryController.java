package com.veryplace.admin.internal.history;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Only reads. An entry must never change, so do not add an address for that. */
@RestController
@RequestMapping("/api/v1/admin/actions")
@RequiredArgsConstructor
class AdminHistoryController {

    private final AdminHistory history;

    @Operation(
            summary = "List what the admin did",
            description = "Who, what, when and why. The newest is first. An entry stays for one year.")
    @GetMapping
    AdminActionsResponse listActions(
            @RequestParam AdminActionGroup group,
            @Parameter(description = "Only what was about this user. Leave it out for all.")
                    @RequestParam(required = false)
                    UUID userId,
            @Parameter(description = "The \"nextCursor\" of the page before. Leave it out for the first page.")
                    @RequestParam(required = false)
                    UUID cursor) {

        return history.findPage(group, userId, cursor);
    }
}
