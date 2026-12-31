/**
 * How many people open VeryPlace. It saves only totals of a day, so it can never say who somebody was or what that person
 * did.
 */
@ApplicationModule(allowedDependencies = {"common"})
package com.veryplace.visits;

import org.springframework.modulith.ApplicationModule;
