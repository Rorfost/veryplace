package com.veryplace.collections.internal.web;

import jakarta.validation.constraints.NotNull;

record MyWorkRequest(@NotNull Boolean isDone) {}
