/**
 * Sharing: links, texts and secrets, and the rules for everything that people share.
 *
 * <p>Other modules, such as files and notes, use {@link com.veryplace.sharing.SharingService} and never check a rule themselves.
 * Its errors are in {@code sharing.errors}, and what the dashboard of a user shows is in {@code sharing.dashboard}.
 */
@ApplicationModule(allowedDependencies = {"account", "common", "controls", "export", "search"})
package com.veryplace.sharing;

import org.springframework.modulith.ApplicationModule;
