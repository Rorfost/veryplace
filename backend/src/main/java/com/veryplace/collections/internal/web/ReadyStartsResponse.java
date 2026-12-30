package com.veryplace.collections.internal.web;

import com.veryplace.collections.NewThing;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.service.ReadyStart;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.stream.Stream;

record ReadyStartsResponse(List<ReadyStartResponse> starts) {

    static ReadyStartsResponse create() {
        return new ReadyStartsResponse(
                Stream.of(ReadyStart.values()).map(ReadyStartResponse::from).toList());
    }

    record ReadyStartResponse(ReadyStart id, String name, String description, List<ReadyPart> parts) {

        static ReadyStartResponse from(ReadyStart start) {
            return new ReadyStartResponse(
                    start,
                    start.getTitle(),
                    start.getDescription(),
                    start.getParts().stream()
                            .map(part -> new ReadyPart(
                                    part.title(),
                                    part.things().stream()
                                            .map(entry -> ReadyThing.from(entry.thing()))
                                            .toList()))
                            .toList());
        }
    }

    /** @param title the heading. Empty for the things above the first one */
    record ReadyPart(@Schema(nullable = true) String title, List<ReadyThing> things) {}

    record ReadyThing(ThingKind kind, String name) {

        static ReadyThing from(NewThing thing) {
            return new ReadyThing(thing.kind(), thing.title());
        }
    }
}
