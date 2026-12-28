package com.veryplace.tasks.internal.service;

import com.veryplace.account.AccountService;
import com.veryplace.tasks.dashboard.DueTask;
import com.veryplace.tasks.dashboard.DueTasks;
import com.veryplace.tasks.internal.persistence.TaskEntity;
import com.veryplace.tasks.internal.persistence.TaskFilter;
import com.veryplace.tasks.internal.persistence.TaskList;
import com.veryplace.tasks.internal.persistence.TaskSort;
import com.veryplace.tasks.internal.persistence.TaskView;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultDueTasks implements DueTasks {

    private static final TaskFilter SOON = new TaskFilter(TaskView.SOON, null, null);

    private final TaskList list;
    private final AccountService accounts;

    @Override
    @Transactional(readOnly = true)
    public List<DueTask> find(UUID accountId, int max) {
        LocalDate today = LocalDate.now(accounts.findTimeZone(accountId));

        return list.find(accountId, today, SOON, TaskSort.DUE_DATE, null, max).stream()
                .map(DefaultDueTasks::toDueTask)
                .toList();
    }

    private static DueTask toDueTask(TaskEntity task) {
        return new DueTask(
                task.getId(),
                task.getTitle(),
                task.getDue().date(),
                task.getDue().time());
    }
}
