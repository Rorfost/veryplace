/**
 * Private tasks. Only the owner can read them, and nothing here is ever shared.
 *
 * <p>Other modules get only numbers, from {@link com.veryplace.tasks.TaskStatistics}. The dashboard of the owner is
 * the only exception, with {@code tasks.dashboard}.
 */
@ApplicationModule(
        allowedDependencies = {"account", "collections", "common", "export", "notification", "search", "tags", "trash"})
package com.veryplace.tasks;

import org.springframework.modulith.ApplicationModule;
