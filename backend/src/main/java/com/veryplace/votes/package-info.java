/**
 * People decide something together in a collection: they vote on its things, or answer a question.
 *
 * <p>Who may open the collection is not decided here, but in {@link com.veryplace.collections.OpenCollections}.
 */
@ApplicationModule(
        allowedDependencies = {
            "access",
            "account",
            "collections",
            "common",
            "export",
            "notification",
            "sharing",
            "sharing :: errors",
            "trash"
        })
package com.veryplace.votes;

import org.springframework.modulith.ApplicationModule;
