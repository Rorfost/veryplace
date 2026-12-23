/**
 * Basics that every module shares, such as API errors.
 *
 * <p>All modules may use this one, so it must not use any of them.
 */
@ApplicationModule(allowedDependencies = {})
package com.veryplace.common;

import org.springframework.modulith.ApplicationModule;
