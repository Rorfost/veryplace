/**
 * Collections: a user puts everything about one topic together, such as notes, files and websites.
 *
 * <p>This module knows which things are in a collection, and their order. It does not know what is in a thing. Every module
 * with things answers for its own kind, with a {@link com.veryplace.collections.Things}.
 */
@ApplicationModule(
        allowedDependencies = {
            "access",
            "account",
            "common",
            "controls",
            "export",
            "notification",
            "search",
            "sharing",
            "sharing :: errors",
            "sharing :: qr-codes",
            "trash"
        })
package com.veryplace.collections;

import org.springframework.modulith.ApplicationModule;
