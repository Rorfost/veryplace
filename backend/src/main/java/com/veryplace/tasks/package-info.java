/**
 * Private tasks. Only the owner can read them. Other people see one only in a collection that its owner shares, and then the
 * module {@code collections} shows it.
 *
 * <p>Other modules get only numbers, from {@link com.veryplace.tasks.TaskStatistics}. The dashboard of the owner is
 * the only exception, with {@code tasks.dashboard}.
 */
@ApplicationModule(
        allowedDependencies = {
            "access",
            "account",
            "collections",
            "common",
            "export",
            "notification",
            "search",
            "tags",
            "trash"
        })
package com.veryplace.tasks;

import org.springframework.modulith.ApplicationModule;
