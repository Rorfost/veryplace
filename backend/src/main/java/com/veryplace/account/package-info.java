/**
 * Accounts: sign up, login and user settings.
 *
 * <p>Almost every module needs accounts, so this module must not use them back. That would create a circle. Add an
 * allowed dependency here only for shared basics, such as errors, sending email or saving a photo.
 *
 * <p>{@link com.veryplace.account.UserDirectory} is only for the module {@code admin}. Its errors are in
 * {@code account.errors}.
 */
@ApplicationModule(allowedDependencies = {"common", "email", "storage"})
package com.veryplace.account;

import org.springframework.modulith.ApplicationModule;
