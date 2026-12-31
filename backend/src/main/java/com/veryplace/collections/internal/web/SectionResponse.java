package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.persistence.Section;
import java.util.UUID;

/** A heading between the things of a collection, such as "Day 1". */
record SectionResponse(UUID id, String title) {

    static SectionResponse from(Section section) {
        return new SectionResponse(section.id(), section.title());
    }
}
