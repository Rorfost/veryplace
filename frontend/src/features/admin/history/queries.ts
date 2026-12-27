import type { ApiAnswer } from "@/lib/api-contract";
import { api } from "@/lib/api-client";
import { usePages } from "../inbox/use-pages";

/** One thing that the admin did: who, what, when and why. */
export type AdminAction = ApiAnswer<"get", "/admin/actions">["items"][number];

/** "CHANGES" is what the admin changed, and "VIEWS" is whose page the admin opened. */
export type ActionGroup = "CHANGES" | "VIEWS";

/** Every request about the history starts with it. */
export const HISTORY_KEY = ["admin", "actions"];

/** The newest first. Without a user, it is about everybody. */
export function useHistory(group: ActionGroup, userId?: string) {
    const filter = { group, ...(userId && { userId }) };

    return usePages([...HISTORY_KEY, filter], ({ signal, cursor }) =>
        api.get("/admin/actions", { signal, query: { ...filter, ...cursor } }),
    );
}
