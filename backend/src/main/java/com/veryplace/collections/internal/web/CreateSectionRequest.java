package com.veryplace.collections.internal.web;

import com.veryplace.common.UserInput;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record CreateSectionRequest(
        @NotBlank @Size(max = CollectionRules.MAX_NAME, message = CollectionRules.NAME_MESSAGE)
        String title) {

    CreateSectionRequest {
        title = UserInput.onOneLine(title);
    }

    /** Leaves out the title, because this could appear in the logs. */
    @Override
    public String toString() {
        return "CreateSectionRequest[hidden]";
    }
}
