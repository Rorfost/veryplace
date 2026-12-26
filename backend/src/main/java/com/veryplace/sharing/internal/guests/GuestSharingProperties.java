package com.veryplace.sharing.internal.guests;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** @param enabled false stops everything new that guests share. What they shared before still works */
@ConfigurationProperties("veryplace.guest-sharing")
record GuestSharingProperties(boolean enabled) {}
