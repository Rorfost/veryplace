import type { ApiAnswer, ApiPath, BodyAndOptions } from "@/lib/api-contract";
import { toDateAndTime } from "@/lib/long-date";
import type { ShareKind } from "../options/share-options-values";

/** A secret has a page of its own, because it opens only one time and nobody can change it. */
export type BoxKind = Exclude<ShareKind, "secret">;

/** Where a file, a note or a collection gets its link. */
export type SharePath = Extract<ApiPath<"post">, `${string}/share`>;

/** A link with its rules, the way its owner sees it. */
export type Share = ApiAnswer<"post", SharePath>;

/** The same for every kind of thing. Visitors never edit a text or a short link. */
export type ShareInBox = Omit<Share, "visitorsCanEdit"> &
    Partial<Pick<Share, "visitorsCanEdit">>;

export type NewRules = BodyAndOptions<"post", SharePath, never>[0];

export type RuleChanges = BodyAndOptions<"patch", SharePath, never>[0];

/** What the user can do in the box. */
export type ShareActions = {
    /** Missing for something that always has a link, such as a text. */
    create?: (rules: NewRules) => Promise<unknown>;
    change: (changes: RuleChanges) => Promise<ShareInBox>;
    /** Deletes only the link. Missing when the page has another place for it. */
    remove?: () => Promise<unknown>;
};

const uses: Record<BoxKind, { can: string; alone: string; more?: string }> = {
    collection: {
        can: "see everything in this collection",
        alone: "Nobody else can see this collection.",
        more: "They see new things at once, but never the things that you keep private.",
    },
    note: {
        can: "read the note",
        alone: "Nobody else can read this note.",
        more: "They always see your latest text, but never its collections or tags.",
    },
    text: { can: "read the text", alone: "Nobody else can read this text." },
    file: {
        can: "download the file",
        alone: "Nobody else can download this file.",
    },
    link: {
        can: "open the website",
        alone: "There is no link to this website yet.",
    },
};

/** Everything else has one owner, and people with the link only look at it. */
export const canBeEdited = (kind: BoxKind) =>
    kind === "note" || kind === "collection";

/** What happens when the user makes a link. The box says it before the click. */
export function describeSharing(kind: BoxKind) {
    const { can, more = "" } = uses[kind];

    return `Everyone who has the link can ${can}, without an account. ${more}`.trim();
}

/** It works now, or later on the day that the owner chose. */
export const isTurnedOn = ({ status }: Pick<ShareInBox, "status">) =>
    status === "ACTIVE" || status === "NOT_OPEN_YET";

/** The answer to "Who can see this?" */
export function describeAccess(
    kind: BoxKind,
    share: ShareInBox | null,
    hasPeople = false,
    hasOtherLink = false,
) {
    const { can, alone, more = "" } = uses[kind];

    if (share?.status === "ACTIVE") {
        return {
            isShared: true,
            who: share.hasPassword
                ? "Anyone with the link and the password"
                : "Anyone with the link",
            text: `They can ${can} without an account. ${more}`.trim(),
        };
    }

    if (share?.status === "NOT_OPEN_YET") {
        return {
            isShared: true,
            who: "Anyone with the link, but not yet",
            text: `From ${toDateAndTime(share.opensAt ?? "")}, they can ${can} without an account.`,
        };
    }

    if (hasOtherLink) {
        return {
            isShared: true,
            who: "Anyone with one of your other links",
            text: `They can ${can} without an account. This link does not work now.`,
        };
    }

    if (hasPeople) {
        return {
            isShared: true,
            who: "Only people in the list",
            text: share
                ? "The link does not work now."
                : "There is no link, so nobody else can open it.",
        };
    }

    return { isShared: false, who: "Only you", text: whyOnlyYou() };

    function whyOnlyYou() {
        switch (share?.status) {
            case undefined:
                return alone;

            case "TURNED_OFF":
                return "The link is turned off. When you share again, the same link works again.";

            default:
                return "The link does not work now.";
        }
    }
}
