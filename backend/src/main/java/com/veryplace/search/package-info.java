/**
 * The search in everything that a user has.
 *
 * <p>This module does not know what it finds. Every module searches its own items, and has a
 * {@link com.veryplace.search.Search} for each kind. So we need no change here for a new kind besides its name in
 * {@link com.veryplace.search.SearchKind}.
 */
@ApplicationModule(allowedDependencies = "common")
package com.veryplace.search;

import org.springframework.modulith.ApplicationModule;
