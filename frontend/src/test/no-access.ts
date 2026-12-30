import type { SharedByMe } from "@/features/access/queries";
import type { Collecting } from "@/features/collections/collecting/queries";
import type { MyProfile } from "@/features/public-profile/queries";

export const nothingShared: SharedByMe = {
    items: [],
    people: 0,
    openLinks: 0,
    openTexts: 0,
};

/** The public profile before the user changes something. */
export const emptyProfile: MyProfile = {
    isOn: false,
    blockReason: null,
    about: null,
    showsPhoto: true,
    layout: "LIST",
    thingsFirst: false,
    links: [],
    things: [],
};

/** A collection into which nobody else puts something. */
export const notCollecting: Collecting = {
    needsLogin: false,
    showsThings: false,
    maxThings: 10,
    link: null,
    waiting: 0,
};

/** Almost every page asks who has access and what is new. In most tests, nobody shares anything. */
export function answerWithoutAccess(path: string) {
    if (path === "/shared-with-me/new") {
        return Response.json({ count: 0 });
    }

    if (path === "/shared-by-me") {
        return Response.json(nothingShared);
    }

    if (path === "/my-profile") {
        return Response.json(emptyProfile);
    }

    if (path.startsWith("/thing-links/")) {
        return Response.json({ links: [], maxLinks: 10 });
    }

    if (path.endsWith("/collecting")) {
        return Response.json(notCollecting);
    }

    if (path.startsWith("/access/")) {
        return Response.json({
            people: [],
            isClosed: false,
            canBeCopied: true,
            through: [],
        });
    }
}
