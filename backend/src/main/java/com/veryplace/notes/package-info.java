/**
 * Private notes. Only the owner can read them, and nothing here is ever shared.
 *
 * <p>Other modules get only numbers, from {@link com.veryplace.notes.NoteStatistics}.
 */
@ApplicationModule(allowedDependencies = {"common", "search", "tags", "trash"})
package com.veryplace.notes;

import org.springframework.modulith.ApplicationModule;
