package com.veryplace.tasks.internal.service;

import com.veryplace.account.TableRemover;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class TaskRemover extends TableRemover {

    TaskRemover(JdbcClient jdbc) {
        super(jdbc, "tasks");
    }
}
