package com.veryplace.tasks.internal.service;

import com.veryplace.account.TimeZoneChanged;
import com.veryplace.tasks.internal.persistence.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** A reminder for 9:00 comes at 9:00 in the new time zone too. */
@Component
@RequiredArgsConstructor
class RemindersAfterMove {

    private final TaskRepository tasks;

    /** In the same transaction, so the settings and the reminders always fit together. */
    @EventListener
    void moveReminders(TimeZoneChanged event) {
        tasks.findAndLockWithComingReminder(event.accountId()).forEach(task -> task.moveReminderTo(event.timeZone()));
    }
}
