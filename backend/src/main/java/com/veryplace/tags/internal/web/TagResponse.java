package com.veryplace.tags.internal.web;

import com.veryplace.tags.internal.persistence.TagEntity;
import java.util.UUID;

record TagResponse(UUID id, String name) {

    static TagResponse from(TagEntity tag) {
        return new TagResponse(tag.getId(), tag.getName());
    }
}
