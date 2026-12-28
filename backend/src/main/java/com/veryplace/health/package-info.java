/**
 * Tells how the server and the services that it needs are doing.
 *
 * <p>It asks the other modules and keeps nothing itself. None of them may use it.
 */
@ApplicationModule(allowedDependencies = "storage")
package com.veryplace.health;

import org.springframework.modulith.ApplicationModule;
