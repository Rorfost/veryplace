package com.veryplace.tasks;

/**
 * How many tasks one user has.
 *
 * @param tasks open and done, without the trash
 */
public record UserTaskNumbers(long tasks, long tasksInTheTrash) {}
