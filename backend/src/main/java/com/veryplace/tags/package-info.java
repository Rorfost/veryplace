/**
 * The tags of a user. One list for the whole account, so notes, tasks and bookmarks can have the same tags.
 *
 * <p>This module does not know which item has which tag. Every module saves this for its own items, checks new tags with
 * {@link com.veryplace.tags.UserTags}, and listens to {@link com.veryplace.tags.TagDeleted}.
 */
@ApplicationModule(allowedDependencies = {"account", "common"})
package com.veryplace.tags;

import org.springframework.modulith.ApplicationModule;
