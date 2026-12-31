package com.veryplace.collections.internal.web;

import com.veryplace.access.AccessKind;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

record SaveCopyRequest(@NotNull AccessKind kind, @NotNull UUID id) {}
