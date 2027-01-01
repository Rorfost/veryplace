/**
 * Comments about a collection, between its owner and the people who are invited.
 *
 * <p>Who may open the collection is not decided here, but in {@link com.veryplace.collections.OpenCollections}.
 */
@ApplicationModule(allowedDependencies = {"access", "account", "collections", "common", "export"})
package com.veryplace.comments;

import org.springframework.modulith.ApplicationModule;
