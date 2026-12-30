/**
 * The public page of a user, with a short text, links and things that the user shares.
 *
 * <p>The name, the username and the photo stay in the module {@code account}. A thing on the page keeps its own link, and
 * {@link com.veryplace.sharing.SharingService} still has all rules for it.
 */
@ApplicationModule(
        allowedDependencies = {"account", "collections", "common", "export", "sharing", "sharing :: qr-codes"})
package com.veryplace.profiles;

import org.springframework.modulith.ApplicationModule;
