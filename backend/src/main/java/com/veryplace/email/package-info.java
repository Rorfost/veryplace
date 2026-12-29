/**
 * Sends emails for every other module.
 *
 * <p>It gets only an address and a message. It must not know about accounts, because accounts use it, and that would
 * create a circle.
 */
@ApplicationModule(allowedDependencies = "common")
package com.veryplace.email;

import org.springframework.modulith.ApplicationModule;
