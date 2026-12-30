package com.veryplace.collections.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.collections.internal.service.OpenDoor;
import com.veryplace.collections.internal.service.OpenDoors;
import java.util.List;
import java.util.UUID;

/**
 * Everything of mine that other people can open.
 *
 * @param items collections, notes and files. The newest is first
 * @param people how many different people are in the lists of the items that I did not close
 * @param openLinks how many of my short links work now. They are not in the items
 * @param openTexts the same for shared texts
 */
record SharedByMeResponse(List<OpenThing> items, int people, int openLinks, int openTexts) {

    static SharedByMeResponse from(OpenDoors doors) {
        return new SharedByMeResponse(
                doors.doors().stream().map(OpenThing::from).toList(),
                doors.people(),
                doors.openLinks(),
                doors.openTexts());
    }

    /**
     * @param name empty for a note without words
     * @param hasLink true when everybody with the link can open it
     * @param links how many links to it work now
     * @param collects true when people with a link can add things to this collection
     * @param canVisitorsEdit true when they can also edit it, with a login
     * @param people how many people are in the list
     * @param isClosed true when I closed it for all others. Then nobody of them can open it
     */
    record OpenThing(
            AccessKind kind,
            UUID itemId,
            String name,
            boolean hasLink,
            int links,
            boolean collects,
            boolean canVisitorsEdit,
            int people,
            boolean isClosed) {

        static OpenThing from(OpenDoor door) {
            return new OpenThing(
                    door.kind(),
                    door.itemId(),
                    door.name(),
                    door.hasLink(),
                    door.links(),
                    door.collects(),
                    door.canVisitorsEdit(),
                    door.people(),
                    door.isClosed());
        }
    }
}
