package com.veryplace.tasks.internal.web;

/** The rules for a task. The database has the same limits for the title and the description. */
final class TaskRules {

    static final int MAX_TITLE = 200;
    static final String TITLE_MESSAGE = "must have 1 to 200 characters";

    static final int MAX_DESCRIPTION = 5000;
    static final String DESCRIPTION_MESSAGE = "must have at most 5,000 characters";

    static final int MAX_TAGS = 20;
    static final String TAGS_MESSAGE = "must have at most 20 tags";

    private TaskRules() {}
}
