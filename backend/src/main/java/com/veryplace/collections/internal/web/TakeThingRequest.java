package com.veryplace.collections.internal.web;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

record TakeThingRequest(@NotNull UUID placeId) {}
