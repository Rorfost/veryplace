import type { components } from "@/lib/api-types";

/** A user like the admin sees one. */
export const someUser: components["schemas"]["User"] = {
    id: "user-1",
    username: "asha",
    name: "Asha Rao",
    email: "asha@example.com",
    status: "ACTIVE",
    signedUpAt: "2026-11-03T09:00:00Z",
};
