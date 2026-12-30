import type { SharedByMe } from "@/features/access/queries";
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

    if (path.startsWith("/access/")) {
        return Response.json({
            people: [],
            isClosed: false,
            canBeCopied: true,
            through: [],
        });
    }
}
