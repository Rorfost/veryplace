/**
 * Notes. Only the owner can read them, people with access, and people who have the link to a shared note. The rules about
 * people are in {@code access}, and the rules of a link in {@code sharing}.
 *
 * <p>Other modules get only numbers, from {@link com.veryplace.notes.NoteStatistics}. The dashboard of the owner is
 * the only exception, with {@code notes.dashboard}.
 */
@ApplicationModule(
        allowedDependencies = {
            "access",
            "account",
            "collections",
            "common",
            "controls",
            "export",
            "files",
            "search",
            "sharing",
            "sharing :: errors",
            "sharing :: qr-codes",
            "tags",
            "trash"
        })
package com.veryplace.notes;

import org.springframework.modulith.ApplicationModule;
