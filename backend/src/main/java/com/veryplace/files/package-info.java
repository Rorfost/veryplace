/**
 * Files: uploads, the list of files of a user, and the links to them. The content itself is in the module
 * {@code storage}, and the rules of a link are in {@code sharing}.
 */
@ApplicationModule(
        allowedDependencies = {
            "access",
            "account",
            "collections",
            "common",
            "controls",
            "email",
            "export",
            "search",
            "storage",
            "sharing",
            "sharing :: errors",
            "sharing :: qr-codes",
            "trash"
        })
package com.veryplace.files;

import org.springframework.modulith.ApplicationModule;
