package com.veryplace.collections.internal.web;

import com.veryplace.common.UserInput;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** @param description what the collection is about, as plain text */
record CreateCollectionRequest(
        @NotBlank @Size(max = CollectionRules.MAX_NAME, message = CollectionRules.NAME_MESSAGE)
        String name,

        @Size(max = CollectionRules.MAX_DESCRIPTION, message = CollectionRules.DESCRIPTION_MESSAGE)
        String description) {

    CreateCollectionRequest {
        name = UserInput.onOneLine(name);
        description = UserInput.onManyLines(description);
    }

    /** Leaves out everything, because this could appear in the logs. */
    @Override
    public String toString() {
        return "CreateCollectionRequest[hidden]";
    }
}
