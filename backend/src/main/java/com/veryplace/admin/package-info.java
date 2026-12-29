/**
 * The admin area: who is the admin, and everything that only the admin can see and do.
 *
 * <p>It may ask the other modules, but none of them may use it. Our security rules know only
 * {@link com.veryplace.common.AdminAccess}.
 */
@ApplicationModule(
        allowedDependencies = {
            "account",
            "account :: errors",
            "bookmarks",
            "collections",
            "common",
            "feedback",
            "feedback :: errors",
            "files",
            "notes",
            "sharing",
            "tasks"
        })
package com.veryplace.admin;

import org.springframework.modulith.ApplicationModule;
