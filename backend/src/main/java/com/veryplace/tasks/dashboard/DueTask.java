package com.veryplace.tasks.dashboard;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/** @param dueTime empty when the whole day is fine */
public record DueTask(UUID id, String title, LocalDate dueDate, LocalTime dueTime) {}
