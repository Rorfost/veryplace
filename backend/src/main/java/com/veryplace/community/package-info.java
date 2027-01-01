/**
 * What people do with the public collections of others: find them, follow their authors and say thank you.
 *
 * <p>A public collection stays in the module {@code collections}, and its author in {@code profiles}. This module only
 * connects them.
 */
@ApplicationModule(
        allowedDependencies = {"access", "account", "collections", "common", "export", "profiles", "sharing :: errors"})
package com.veryplace.community;

import org.springframework.modulith.ApplicationModule;
