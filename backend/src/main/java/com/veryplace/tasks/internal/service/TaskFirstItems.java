package com.veryplace.tasks.internal.service;

import com.veryplace.account.TableFirstItems;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class TaskFirstItems extends TableFirstItems {

    TaskFirstItems(JdbcClient jdbc) {
        super(jdbc, "tasks");
    }
}
