/**
 * Private tasks. Only the owner can read them, and nothing here is ever shared.
 *
 * <p>Other modules get only numbers, from {@link com.veryplace.tasks.TaskStatistics}.
 */
@ApplicationModule(allowedDependencies = {"account", "common", "notification", "search", "tags", "trash"})
package com.veryplace.tasks;

import org.springframework.modulith.ApplicationModule;
