package com.veryplace.account;

import java.time.Instant;
import java.util.UUID;

/** The account data that other modules may see. Never add passwords, login details or roles. */
public record Account(UUID id, String email, String name, Instant createdAt) {}
