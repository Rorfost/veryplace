/**
 * Notes. Only the owner can read them, and people who have the link to a shared note. The rules of a link are in
 * {@code sharing}.
 *
 * <p>Other modules get only numbers, from {@link com.veryplace.notes.NoteStatistics}. The dashboard of the owner is
 * the only exception, with {@code notes.dashboard}.
 */
@ApplicationModule(
        allowedDependencies = {
            "account",
            "collections",
            "common",
            "export",
            "search",
            "sharing",
            "sharing :: errors",
            "sharing :: qr-codes",
            "tags",
            "trash"
        })
package com.veryplace.notes;

import org.springframework.modulith.ApplicationModule;
