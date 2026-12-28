/**
 * The first page after the login: a few items of each kind, in one answer.
 *
 * <p>It asks the other modules and keeps nothing itself. None of them may use it.
 */
@ApplicationModule(
        allowedDependencies = {
            "bookmarks :: dashboard",
            "notes :: dashboard",
            "sharing :: dashboard",
            "tasks :: dashboard"
        })
package com.veryplace.dashboard;

import org.springframework.modulith.ApplicationModule;
