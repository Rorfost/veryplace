package com.veryplace.access.internal.web;

import jakarta.validation.constraints.NotNull;

/** @param canBeCopied everybody who can open the thing can save an own copy of it */
record ChangeThingAccessRequest(
        @NotNull(message = "must be true or false") Boolean canBeCopied) {}
