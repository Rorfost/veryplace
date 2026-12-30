package com.veryplace.admin.internal.controls;

import jakarta.validation.constraints.NotNull;

record ChangeSwitchRequest(@NotNull Boolean isOn) {}
