package com.veryplace.votes.internal.service;

import java.time.LocalDate;

/** @param day only for a day. Then the text has the same day in words */
public record NewAnswer(String text, LocalDate day) {}
