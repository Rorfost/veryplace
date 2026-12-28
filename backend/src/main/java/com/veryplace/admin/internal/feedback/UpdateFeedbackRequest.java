package com.veryplace.admin.internal.feedback;

import com.veryplace.feedback.WorkStatus;
import jakarta.validation.constraints.NotNull;

record UpdateFeedbackRequest(@NotNull WorkStatus status) {}
