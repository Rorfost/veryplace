package com.veryplace.tasks.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Also for the task of another user and for a task in the trash. */
public class TaskNotFoundException extends ApiException {

    TaskNotFoundException() {
        super(HttpStatus.NOT_FOUND, "TASK_NOT_FOUND", "This task does not exist. Maybe it was deleted.");
    }
}
