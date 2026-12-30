package com.veryplace.collections.internal.web;

import java.time.Instant;

/** @param remindAt without it, there is no reminder */
record WorkReminderRequest(Instant remindAt) {}
