/**
 * Accounts: sign up, login and user settings.
 *
 * <p>Almost every module needs accounts, so this module must not use them back. That would create a circle. Add an
 * allowed dependency here only for shared basics, such as errors, sending email or saving a photo.
 *
 * <p>{@link com.veryplace.account.UserDirectory} and {@link com.veryplace.account.UserActions} are only for the admin.
 * Their errors are in {@code account.errors}.
 */
@ApplicationModule(allowedDependencies = {"common", "controls", "email", "storage"})
package com.veryplace.account;

import org.springframework.modulith.ApplicationModule;
