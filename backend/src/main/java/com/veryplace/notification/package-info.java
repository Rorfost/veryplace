/**
 * Tells users about their own things, such as a task that is due.
 *
 * <p>Other modules give what they have to say to {@link com.veryplace.notification.Notifications}. Only this module knows
 * how the message goes out, how it looks, and how many are too many.
 */
@ApplicationModule(allowedDependencies = {"account", "common", "email"})
package com.veryplace.notification;

import org.springframework.modulith.ApplicationModule;
