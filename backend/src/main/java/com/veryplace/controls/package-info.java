/**
 * What the admin can change while the app runs: parts that are on or off, and one message to everybody.
 *
 * <p>Other modules only ask it. The addresses for the admin are in the module {@code admin}.
 */
@ApplicationModule(allowedDependencies = {"common"})
package com.veryplace.controls;

import org.springframework.modulith.ApplicationModule;
