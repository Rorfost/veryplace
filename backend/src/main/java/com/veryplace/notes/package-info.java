/**
 * Private notes. Only the owner can read them, and nothing here is ever shared.
 *
 * <p>Other modules get only numbers, from {@link com.veryplace.notes.NoteStatistics}. The dashboard of the owner is
 * the only exception, with {@code notes.dashboard}.
 */
@ApplicationModule(allowedDependencies = {"account", "common", "export", "search", "tags", "trash"})
package com.veryplace.notes;

import org.springframework.modulith.ApplicationModule;
