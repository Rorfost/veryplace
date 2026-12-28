/**
 * The export: one ZIP file with everything that a user has in VeryPlace.
 *
 * <p>This module does not know what is in it. Every module with private data has an {@link com.veryplace.export.ExportPart}
 * that writes its own files, so we need no change here for a new kind besides a line in the text for the user. Only the
 * part of the account is here, because the module {@code account} must not know this one.
 */
@ApplicationModule(allowedDependencies = {"account", "account :: errors", "common"})
package com.veryplace.export;

import org.springframework.modulith.ApplicationModule;
