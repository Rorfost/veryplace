package com.veryplace.account.internal.persistence;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** @param lastActiveOn empty when the user never opened VeryPlace after the login */
public record NewUser(UUID id, Instant confirmedAt, LocalDate lastActiveOn) {}
