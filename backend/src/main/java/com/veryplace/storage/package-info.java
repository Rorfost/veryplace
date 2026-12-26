/**
 * Keeps the content of files for every other module.
 *
 * <p>It gets only a key and the content. It must not know who owns a file or who may open it. The module that uses it
 * checks this before.
 */
@ApplicationModule(allowedDependencies = {})
package com.veryplace.storage;

import org.springframework.modulith.ApplicationModule;
