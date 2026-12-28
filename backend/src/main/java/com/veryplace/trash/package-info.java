/**
 * The trash: one list with the deleted items of all kinds, "Delete forever" and "Empty trash".
 *
 * <p>This module does not know what it shows. Every module with a trash keeps its own items and has a
 * {@link com.veryplace.trash.Trash} for them, so we need no change here for a new kind besides its name in
 * {@link com.veryplace.trash.TrashKind}. Restoring belongs to the module of the item too.
 */
@ApplicationModule(allowedDependencies = "common")
package com.veryplace.trash;

import org.springframework.modulith.ApplicationModule;
