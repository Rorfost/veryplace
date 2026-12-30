/** What people tell us: problems and ideas of users, and reports about shared content. */
@ApplicationModule(
        allowedDependencies = {
            "account",
            "collections",
            "common",
            "email",
            "export",
            "profiles",
            "sharing",
            "sharing :: errors",
            "storage"
        })
package com.veryplace.feedback;

import org.springframework.modulith.ApplicationModule;
