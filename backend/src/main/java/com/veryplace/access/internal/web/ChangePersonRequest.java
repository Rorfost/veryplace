package com.veryplace.access.internal.web;

import com.veryplace.access.Right;
import jakarta.validation.constraints.NotNull;

record ChangePersonRequest(
        @NotNull(message = "must be a right") Right right) {}
