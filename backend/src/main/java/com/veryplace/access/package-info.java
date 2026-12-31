/**
 * Access: which person can open or change which thing of somebody else. The rules of a link are in {@code sharing}.
 *
 * <p>Every module asks the same question here, with {@link com.veryplace.access.AccessService}, and none has a rule of its
 * own. What this module needs to know about the things, it asks with {@link com.veryplace.access.ThingDirectory}.
 */
@ApplicationModule(allowedDependencies = {"account", "common", "email", "export"})
package com.veryplace.access;

import org.springframework.modulith.ApplicationModule;
