package com.veryplace.tasks.internal.web;

import com.veryplace.common.UserInput;

/** The description of a task. */
final class Description {

    private Description() {}

    /** Returns {@code null} when nothing is left, because an empty description is no description. */
    static String clean(String typed) {
        String text = UserInput.removeSpacesAround(UserInput.removeBrokenCharacters(typed));

        return text == null || text.isEmpty() ? null : text;
    }
}
