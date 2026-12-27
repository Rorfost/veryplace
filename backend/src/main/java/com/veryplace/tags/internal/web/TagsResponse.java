package com.veryplace.tags.internal.web;

import com.veryplace.tags.internal.persistence.TagEntity;
import java.util.List;

/** All tags at once, because the website needs their names in every list. */
record TagsResponse(List<TagResponse> items) {

    static TagsResponse from(List<TagEntity> tags) {
        return new TagsResponse(tags.stream().map(TagResponse::from).toList());
    }
}
