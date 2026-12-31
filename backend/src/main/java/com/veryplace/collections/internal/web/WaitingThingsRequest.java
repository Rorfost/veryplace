package com.veryplace.collections.internal.web;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

record WaitingThingsRequest(@NotEmpty @Size(max = 100) Set<@NotNull UUID> ids) {}
