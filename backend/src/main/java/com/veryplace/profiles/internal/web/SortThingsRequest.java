package com.veryplace.profiles.internal.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** @param thingIds in their new order */
record SortThingsRequest(@NotNull @Size(max = 100) List<@NotNull UUID> thingIds) {}
