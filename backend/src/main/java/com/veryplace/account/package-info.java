/**
 * Accounts: sign up, login and user settings.
 *
 * <p>Almost every module needs accounts, so this module must not use them back. That would create a circle. Add an
 * allowed dependency here only for shared basics, such as errors or sending email.
 */
@ApplicationModule(allowedDependencies = {"common", "email"})
package com.veryplace.account;

import org.springframework.modulith.ApplicationModule;
