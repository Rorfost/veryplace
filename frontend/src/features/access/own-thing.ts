import type { ApiAnswer } from "@/lib/api-contract";

/** What a user may do with a thing, and whose thing it is. */
export type MyAccess = ApiAnswer<"get", "/notes/{noteId}">["access"];

/** Right after the user made it, before the backend says it. */
export const toAnOwnThing: MyAccess = {
    right: "OWNER",
    owner: null,
    canSaveCopy: true,
};

export const isMine = ({ right }: MyAccess) => right === "OWNER";

/** Puts new things into a collection, and changes only these. */
export const canOnlyAdd = ({ right }: MyAccess) => right === "ADD";

export const canEdit = ({ right }: MyAccess) =>
    right === "OWNER" || right === "EDIT";
