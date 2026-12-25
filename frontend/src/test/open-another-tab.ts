import { vi } from "vitest";

/** Loads our script for the logout again, as every tab does. Returns it as the other tab sees it. */
export async function openAnotherTab() {
    vi.resetModules();

    return import("@/features/account/session/logout-signal");
}
