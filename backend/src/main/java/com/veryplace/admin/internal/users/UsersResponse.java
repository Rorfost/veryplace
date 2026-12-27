package com.veryplace.admin.internal.users;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/** @param nextCursor send it back to get the next page. Empty on the last page */
record UsersResponse(
        List<UserRowResponse> items,
        @Schema(nullable = true) UUID nextCursor) {}
